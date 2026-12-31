package com.kugadrive.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media.MediaBrowserServiceCompat

/**
 * Android Auto MEDIA uygulaması.
 * İlk prototipte kök menü yalnızca Radyo ve Müzik Arşivim içerir.
 */
class KugaMediaService : MediaBrowserServiceCompat() {

    private data class Track(
        val id: String,
        val title: String,
        val artist: String,
        val uri: Uri,
        val radio: Boolean = false,
        val duration: Long = 0L,
        val artUri: Uri? = null
    )

    private lateinit var session: MediaSessionCompat
    private lateinit var audioManager: AudioManager
    private var player: MediaPlayer? = null
    private var queue: List<Track> = emptyList()
    private var index = -1
    private var focusRequest: AudioFocusRequest? = null
    private var currentTrack: Track? = null

    private val radioStations = listOf(
        Track("radio_trt_fm", "TRT FM", "Canlı radyo", Uri.parse("https://radio-trtfm.live.trt.com.tr/master.m3u8"), true),
        Track("radio_1", "TRT Radyo 1", "Canlı radyo", Uri.parse("https://radio-trtradyo1.live.trt.com.tr/master.m3u8"), true),
        Track("radio_3", "TRT Radyo 3", "Canlı radyo", Uri.parse("https://radio-trtradyo3.live.trt.com.tr/master.m3u8"), true),
        Track("radio_nagme", "TRT Nağme", "Canlı radyo", Uri.parse("https://radio-trtnagme.live.trt.com.tr/master.m3u8"), true),
        Track("radio_turku", "TRT Türkü", "Canlı radyo", Uri.parse("https://radio-trtturku.live.trt.com.tr/master.m3u8"), true),
        Track("radio_haber", "TRT Radyo Haber", "Canlı radyo", Uri.parse("https://radio-trtradyohaber.live.trt.com.tr/master.m3u8"), true)
    )

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "KUGA COPPER medya", NotificationManager.IMPORTANCE_LOW)
        )
        session = MediaSessionCompat(this, "KugaCopperMedia").apply {
            setCallback(callback)
            isActive = true
        }
        sessionToken = session.sessionToken
        setState(PlaybackStateCompat.STATE_NONE)
    }

    override fun onDestroy() {
        releasePlayer()
        session.release()
        super.onDestroy()
    }

    override fun onGetRoot(clientPackageName: String, clientUid: Int, rootHints: Bundle?): BrowserRoot =
        BrowserRoot(ROOT, null)

    override fun onLoadChildren(
        parentId: String,
        result: Result<MutableList<MediaBrowserCompat.MediaItem>>
    ) {
        when (parentId) {
            ROOT -> {
                val items = listOf(
                    folder(RADIO_FOLDER, "Radyo", "Canlı radyo istasyonları"),
                    folder(MUSIC_FOLDER, "Müzik Arşivim", "Telefona kayıtlı müzikler")
                )
                result.sendResult(items.toMutableList())
            }
            RADIO_FOLDER -> result.sendResult(radioStations.map { playable(it) }.toMutableList())
            MUSIC_FOLDER -> {
                result.detach()
                Thread {
                    val tracks = loadTracks()
                    val items = tracks.map { playable(it) }.toMutableList()
                    result.sendResult(items)
                }.start()
            }
            else -> result.sendResult(mutableListOf())
        }
    }

    private fun folder(id: String, title: String, subtitle: String): MediaBrowserCompat.MediaItem {
        val d = MediaDescriptionCompat.Builder()
            .setMediaId(id)
            .setTitle(title)
            .setSubtitle(subtitle)
            .build()
        return MediaBrowserCompat.MediaItem(d, MediaBrowserCompat.MediaItem.FLAG_BROWSABLE)
    }

    private fun playable(track: Track): MediaBrowserCompat.MediaItem {
        val d = MediaDescriptionCompat.Builder()
            .setMediaId(track.id)
            .setTitle(track.title)
            .setSubtitle(track.artist)
            .setIconUri(track.artUri)
            .build()
        return MediaBrowserCompat.MediaItem(d, MediaBrowserCompat.MediaItem.FLAG_PLAYABLE)
    }

    private fun loadTracks(): List<Track> {
        val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) return emptyList()

        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID
        )
        val list = ArrayList<Track>()
        contentResolver.query(
            base, projection, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                list += Track(
                    "music_$id",
                    c.getString(1) ?: "Bilinmeyen parça",
                    c.getString(2) ?: "Bilinmeyen sanatçı",
                    ContentUris.withAppendedId(base, id),
                    false,
                    c.getLong(3),
                    Uri.parse("content://media/external/audio/albumart/" + c.getLong(4))
                )
            }
        }
        return list
    }

    private val callback = object : MediaSessionCompat.Callback() {
        override fun onPlayFromMediaId(mediaId: String, extras: Bundle?) {
            when {
                mediaId.startsWith("radio_") -> {
                    queue = radioStations
                    val i = queue.indexOfFirst { it.id == mediaId }
                    if (i >= 0) playIndex(i)
                }
                mediaId.startsWith("music_") -> {
                    if (queue.none { it.id.startsWith("music_") }) queue = loadTracks()
                    val i = queue.indexOfFirst { it.id == mediaId }
                    if (i >= 0) playIndex(i)
                }
            }
        }

        override fun onPlay() {
            val p = player
            if (p != null) {
                if (requestFocus()) {
                    p.start()
                    setState(PlaybackStateCompat.STATE_PLAYING)
                }
            } else if (queue.isNotEmpty()) {
                playIndex(if (index >= 0) index else 0)
            }
        }

        override fun onPause() {
            try { player?.pause() } catch (_: Exception) { }
            setState(PlaybackStateCompat.STATE_PAUSED)
        }

        override fun onSkipToNext() = next(1)
        override fun onSkipToPrevious() = next(-1)

        override fun onFastForward() {
            val position = try { player?.currentPosition?.toLong() ?: 0L } catch (_: Exception) { 0L }
            onSeekTo(position + 10000L)
        }

        override fun onRewind() {
            val position = try { player?.currentPosition?.toLong() ?: 0L } catch (_: Exception) { 0L }
            onSeekTo((position - 10000L).coerceAtLeast(0L))
        }

        override fun onSeekTo(pos: Long) {
            try {
                player?.seekTo(pos.coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                setState(if (player?.isPlaying == true) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED)
            } catch (_: Exception) { }
        }

        override fun onStop() {
            releasePlayer()
            currentTrack = null
            setState(PlaybackStateCompat.STATE_STOPPED)
            ServiceCompat.stopForeground(this@KugaMediaService, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun next(direction: Int) {
        if (queue.isEmpty()) return
        val nextIndex = (index + direction + queue.size) % queue.size
        playIndex(nextIndex)
    }

    private fun playIndex(i: Int) {
        val track = queue.getOrNull(i) ?: return
        index = i
        currentTrack = track
        releasePlayer()
        if (!requestFocus()) return

        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, track.id)
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, track.title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, track.artist)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, track.duration)
                .apply {
                    track.artUri?.let { putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, it.toString()) }
                }
                .build()
        )
        setState(PlaybackStateCompat.STATE_BUFFERING)

        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setOnPreparedListener {
                    it.start()
                    setState(PlaybackStateCompat.STATE_PLAYING)
                }
                setOnErrorListener { _, _, _ ->
                    setState(PlaybackStateCompat.STATE_ERROR)
                    true
                }
                setDataSource(this@KugaMediaService, track.uri)
                prepareAsync()
            }
        } catch (_: Exception) {
            setState(PlaybackStateCompat.STATE_ERROR)
        }
    }

    private fun releasePlayer() {
        try { player?.reset() } catch (_: Exception) { }
        try { player?.release() } catch (_: Exception) { }
        player = null
        focusRequest?.let {
            if (Build.VERSION.SDK_INT >= 26) audioManager.abandonAudioFocusRequest(it)
        }
        focusRequest = null
    }

    private fun requestFocus(): Boolean {
        if (Build.VERSION.SDK_INT >= 26) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener { change ->
                    when (change) {
                        AudioManager.AUDIOFOCUS_LOSS,
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> callback.onPause()
                        else -> Unit
                    }
                }
                .build()
            focusRequest = req
            return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        @Suppress("DEPRECATION")
        return audioManager.requestAudioFocus(
            { change -> if (change <= 0) callback.onPause() },
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN
        ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun setState(state: Int) {
        val position = try {
            player?.currentPosition?.toLong() ?: PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN
        } catch (_: Exception) {
            PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN
        }
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_STOP or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_SEEK_TO or PlaybackStateCompat.ACTION_PLAY_FROM_MEDIA_ID
                )
                .setState(state, position, 1f)
                .build()
        )
        try {
            if (state == PlaybackStateCompat.STATE_PLAYING) {
                ContextCompat.startForegroundService(this, Intent(this, KugaMediaService::class.java))
                ServiceCompat.startForeground(
                    this, NOTIF_ID, notification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else if (state == PlaybackStateCompat.STATE_PAUSED) {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
            }
        } catch (_: Exception) { }
    }

    private fun notification() = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(currentTrack?.title ?: getString(R.string.app_name))
        .setContentText(currentTrack?.artist ?: "Medya oynatıcı")
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
        )
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setStyle(androidx.media.app.NotificationCompat.MediaStyle().setMediaSession(session.sessionToken))
        .build()

    companion object {
        private const val ROOT = "kuga_root"
        private const val RADIO_FOLDER = "folder_radio"
        private const val MUSIC_FOLDER = "folder_music"
        private const val CHANNEL = "kuga_copper_media"
        private const val NOTIF_ID = 42
    }
}
