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
 * Android Auto'nun medya uygulaması olarak gördüğü servis.
 * Telefondaki müzikleri listeler ve çalar. (İskelet: radyo/podcast sonra eklenecek.)
 */
class KugaMediaService : MediaBrowserServiceCompat() {

    private data class Track(val id: Long, val title: String, val artist: String, val uri: Uri)

    private lateinit var session: MediaSessionCompat
    private lateinit var audioManager: AudioManager
    private var player: MediaPlayer? = null
    private var queue: List<Track> = emptyList()
    private var index = -1
    private var focusRequest: AudioFocusRequest? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "KugaDrive müzik", NotificationManager.IMPORTANCE_LOW)
        )
        session = MediaSessionCompat(this, "KugaDrive").apply {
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
        if (parentId != ROOT) {
            result.sendResult(mutableListOf())
            return
        }
        result.detach()
        Thread {
            queue = loadTracks()
            val items = queue.map {
                val d = MediaDescriptionCompat.Builder()
                    .setMediaId(it.id.toString())
                    .setTitle(it.title)
                    .setSubtitle(it.artist)
                    .build()
                MediaBrowserCompat.MediaItem(d, MediaBrowserCompat.MediaItem.FLAG_PLAYABLE)
            }.toMutableList()
            result.sendResult(items)
        }.start()
    }

    private fun loadTracks(): List<Track> {
        val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) return emptyList()

        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val proj = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )
        val list = ArrayList<Track>()
        contentResolver.query(
            base, proj, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                list += Track(id, c.getString(1) ?: "?", c.getString(2) ?: "", ContentUris.withAppendedId(base, id))
            }
        }
        return list
    }

    private val callback = object : MediaSessionCompat.Callback() {
        override fun onPlayFromMediaId(mediaId: String, extras: Bundle?) {
            if (queue.isEmpty()) queue = loadTracks()
            val i = queue.indexOfFirst { it.id.toString() == mediaId }
            if (i >= 0) playIndex(i)
        }

        override fun onPlay() {
            val p = player
            if (p != null) {
                if (requestFocus()) { p.start(); setState(PlaybackStateCompat.STATE_PLAYING) }
            } else {
                if (queue.isEmpty()) queue = loadTracks()
                if (queue.isNotEmpty()) playIndex(if (index >= 0) index else 0)
            }
        }

        override fun onPause() {
            player?.pause()
            setState(PlaybackStateCompat.STATE_PAUSED)
        }

        override fun onSkipToNext() = next()
        override fun onSkipToPrevious() {
            if (queue.isNotEmpty()) playIndex((index - 1 + queue.size) % queue.size)
        }

        override fun onStop() {
            releasePlayer()
            setState(PlaybackStateCompat.STATE_STOPPED)
            ServiceCompat.stopForeground(this@KugaMediaService, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun next() {
        if (queue.isNotEmpty()) playIndex((index + 1) % queue.size)
    }

    private fun playIndex(i: Int) {
        val t = queue.getOrNull(i) ?: return
        index = i
        releasePlayer()
        if (!requestFocus()) return
        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, t.title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, t.artist)
                .build()
        )
        setState(PlaybackStateCompat.STATE_BUFFERING)
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setDataSource(this@KugaMediaService, t.uri)
            setOnPreparedListener { it.start(); setState(PlaybackStateCompat.STATE_PLAYING) }
            setOnCompletionListener { next() }
            setOnErrorListener { _, _, _ -> next(); true }
            prepareAsync()
        }
    }

    private fun releasePlayer() {
        player?.release()
        player = null
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    private fun requestFocus(): Boolean {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener { change ->
                when (change) {
                    AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> callback.onPause()
                    else -> Unit
                }
            }
            .build()
        focusRequest = req
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun setState(state: Int) {
        val pos: Long = (try { player?.currentPosition?.toLong() } catch (_: Exception) { null })
            ?: PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_STOP or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_PLAY_FROM_MEDIA_ID
                )
                .setState(state, pos, 1f)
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
        } catch (_: Exception) {
            // Arka planda foreground başlatılamazsa müzik yine de çalar.
        }
    }

    private fun notification() = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(queue.getOrNull(index)?.title ?: getString(R.string.app_name))
        .setContentText(queue.getOrNull(index)?.artist)
        .setContentIntent(
            PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        )
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setStyle(androidx.media.app.NotificationCompat.MediaStyle().setMediaSession(session.sessionToken))
        .build()

    companion object {
        private const val ROOT = "kuga_root"
        private const val CHANNEL = "kuga_music"
        private const val NOTIF_ID = 1
    }
}
