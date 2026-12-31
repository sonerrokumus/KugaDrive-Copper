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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.AudioAttributes as Media3AudioAttributes
import androidx.media3.exoplayer.ExoPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import org.json.JSONArray

/**
 * Android Auto MEDIA uygulaması.
 * İlk prototipte kök menü yalnızca Radyo ve Müzik Arşivim içerir.
 */
class KugaMediaService : MediaBrowserServiceCompat() {
    // AA launch bridge: the dedicated Kuga UI is started from the playable root action.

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
    private var player: ExoPlayer? = null
    private var queue: List<Track> = emptyList()
    private var index = -1
    private var focusRequest: AudioFocusRequest? = null
    private var currentTrack: Track? = null
    private var isPrepared = false
    private var retryCount = 0
    private val retryHandler = Handler(Looper.getMainLooper())
    private var retryTask: Runnable? = null

    private fun loadRadioStations(): List<Track> {
        // Türkiye genelinde popüler ulusal yayınlar ve TRT'nin ulusal/bölgesel kanalları.
        val stations = mutableListOf(
            Track("radio_power_turk", "Power Türk", "Pop • Türkçe hitler", Uri.parse("https://live.powerapp.com.tr/powerturk/abr/playlist.m3u8"), true),
            Track("radio_kral_fm", "Kral FM", "Türkçe • Arabesk", Uri.parse("https://dygedge2.radyotvonline.net/kralfm/playlist.m3u8"), true),
            Track("radio_trt_fm", "TRT FM", "TRT • Müzik ve eğlence", Uri.parse("https://radio-trtfm.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_1", "TRT Radyo 1", "Haber • Kültür • Program", Uri.parse("https://radio-trtradyo1.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_3", "TRT Radyo 3", "Klasik • Caz • Rock", Uri.parse("https://radio-trtradyo3.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_turku", "TRT Türkü", "Türk halk müziği", Uri.parse("https://radio-trtturku.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_nagme", "TRT Nağme", "Türk sanat müziği", Uri.parse("https://radio-trtnagme.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_haber", "TRT Radyo Haber", "Haber", Uri.parse("https://radio-trtradyohaber.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_cukurova", "TRT Çukurova", "Bölgesel • Akdeniz", Uri.parse("https://radio-trtcukurova.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_trabzon", "TRT Trabzon", "Bölgesel • Karadeniz", Uri.parse("https://radio-trttrabzon.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_gap", "TRT GAP Diyarbakır", "Bölgesel • Güneydoğu", Uri.parse("https://radio-trtgap.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_antalya", "TRT Antalya", "Bölgesel • Akdeniz", Uri.parse("https://radio-trtantalya.live.trt.com.tr/master.m3u8"), true),
            Track("radio_trt_erzurum", "TRT Erzurum", "Bölgesel • Doğu Anadolu", Uri.parse("https://radio-trterzurum.live.trt.com.tr/master.m3u8"), true),
            Track("radio_power_pop", "Power Pop", "Pop • 70'ler, 80'ler, 90'lar", Uri.parse("https://listen.powerapp.com.tr/powerpop/128/chunks.m3u8"), true),
            Track("radio_slowturk", "SlowTürk", "Slow • Romantik", Uri.parse("https://stream.radyotvonline.net/hls/play/slowturk.m3u8"), true),
            Track("radio_alem", "Alem FM", "Türkçe pop", Uri.parse("https://turkmedya.radyotvonline.net/alemfmaac"), true),
            Track("radio_joyturk", "JoyTürk", "Türkçe rock/pop", Uri.parse("https://playerservices.streamtheworld.com/api/livestream-redirect/JOY_TURK_SC"), true),
            Track("radio_joyturk_mp3", "JoyTürk FM", "Türkçe müzik", Uri.parse("https://playerservices.streamtheworld.com/api/livestream-redirect/JOY_TURK_ITUNES.mp3"), true),
            Track("radio_superfm", "Süper FM", "Pop", Uri.parse("https://playerservices.streamtheworld.com/api/livestream-redirect/SUPER_FM_SC"), true),
            Track("radio_metro", "Metro FM", "Yabancı hitler", Uri.parse("https://playerservices.streamtheworld.com/api/livestream-redirect/METRO_FM_SC"), true),
            Track("radio_virgin", "Virgin Radio Türkiye", "Pop • Rock", Uri.parse("https://playerservices.streamtheworld.com/api/livestream-redirect/VIRGIN_RADIO_ITUNES.mp3"), true),
            Track("radio_kral_turk", "Kral Türk FM", "Türkçe müzik", Uri.parse("https://live.radyositesihazir.com/8032/stream"), true),
            Track("radio_fenomen", "Radyo Fenomen", "Dance • Pop", Uri.parse("https://live.radyofenomen.com/fenomen/128/icecast.audio"), true),
            Track("radio_sputnik", "Radyo Sputnik", "Haber • Müzik", Uri.parse("https://icecast-rian.cdnvideo.ru/voicestm"), true),
            Track("radio_seymen", "Radyo Seymen", "Türkü • Ankara", Uri.parse("https://yayin.radyoseymen.com.tr:1070/stream"), true),
            Track("radio_vav", "Vav Radyo", "Kültür • Maneviyat", Uri.parse("https://trkvz-radyolar.ercdn.net/radyovav/playlist.m3u8"), true),
            Track("radio_turkuro", "TürküRadyo", "Türk halk müziği", Uri.parse("https://yayin.turkhosted.com/4591/stream"), true),
            Track("radio_istanbul", "İstanbul FM", "Türkçe pop", Uri.parse("https://yayin.istanbulfm.com.tr/istanbulfm/playlist.m3u8"), true),
            Track("radio_alaturka", "Radyo Alaturka", "Türk sanat müziği", Uri.parse("https://yayin.jumboserver.net:9100/stream"), true),
            Track("radio_halk", "Halk Radyo", "Haber • Müzik", Uri.parse("https://anadolu.liderhost.com.tr:10876/;"), true),
            Track("radio_kalp", "Kalp FM", "Slow • Nostalji", Uri.parse("https://yayin.kalpfm.com:8080/"), true)
        )
        val saved = runCatching {
            JSONArray(getSharedPreferences(RADIO_PREFS, MODE_PRIVATE).getString(RADIO_CUSTOM_KEY, "[]"))
        }.getOrNull() ?: return stations
        for (i in 0 until saved.length()) {
            val item = saved.optJSONObject(i) ?: continue
            val id = item.optString("id")
            val name = item.optString("name").trim()
            val url = item.optString("url").trim()
            val uri = runCatching { Uri.parse(url) }.getOrNull() ?: continue
            if (!id.startsWith("radio_custom_") || name.isEmpty() ||
                (uri.scheme != "https" && uri.scheme != "http") || uri.host.isNullOrBlank()
            ) continue
            stations.add(Track(id, name, "Kullanıcı yayını", uri, true))
        }
        return stations
    }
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
        retryTask?.let { retryHandler.removeCallbacks(it) }
        retryTask = null
        releasePlayer()
        session.release()
        super.onDestroy()
    }

    override fun onGetRoot(clientPackageName: String, clientUid: Int, rootHints: Bundle?): BrowserRoot =
        BrowserRoot(if (clientPackageName == GEARHEAD_PACKAGE) AA_ROOT else ROOT, null)

    override fun onLoadChildren(
        parentId: String,
        result: Result<MutableList<MediaBrowserCompat.MediaItem>>
    ) {
        when (parentId) {
            AA_ROOT -> {
                // Mola/Fermata gibi: Android Auto medya listesindeki ilk öğe,
                // özel araç ekranı arayüzünü başlatan bir eylemdir.
                val items = listOf(
                    playableAction(OPEN_UI_ID, "KUGA COPPER ANA EKRAN", "KugaDrive araç arayüzünü aç"),
                    folder(RADIO_FOLDER, "Radyo", "Canlı radyo istasyonları"),
                    folder(MUSIC_FOLDER, "Müzik Arşivim", "Telefona kayıtlı müzikler")
                )
                result.sendResult(items.toMutableList())
            }
            ROOT -> {
                val items = listOf(
                    folder(RADIO_FOLDER, "Radyo", "Canlı radyo istasyonları"),
                    folder(MUSIC_FOLDER, "Müzik Arşivim", "Telefona kayıtlı müzikler")
                )
                result.sendResult(items.toMutableList())
            }
            RADIO_FOLDER -> result.sendResult(loadRadioStations().map { playable(it) }.toMutableList())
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

    private fun playableAction(id: String, title: String, subtitle: String): MediaBrowserCompat.MediaItem {
        val description = MediaDescriptionCompat.Builder()
            .setMediaId(id)
            .setTitle(title)
            .setSubtitle(subtitle)
            .build()
        return MediaBrowserCompat.MediaItem(description, MediaBrowserCompat.MediaItem.FLAG_PLAYABLE)
    }

    override fun onLoadItem(itemId: String, result: Result<MediaBrowserCompat.MediaItem>) {
        if (itemId == OPEN_UI_ID) {
            result.sendResult(playableAction(
                OPEN_UI_ID,
                "KUGA COPPER ANA EKRAN",
                "KugaDrive araç arayüzünü aç"
            ))
        } else {
            result.sendResult(null)
        }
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
                mediaId == OPEN_UI_ID -> {
                    setState(PlaybackStateCompat.STATE_CONNECTING)
                    KugaProjectionLauncher.open(this@KugaMediaService) { result ->
                        when (result) {
                            KugaProjectionLauncher.Result.STARTED -> setState(PlaybackStateCompat.STATE_PAUSED)
                            KugaProjectionLauncher.Result.REJECTED,
                            KugaProjectionLauncher.Result.FAILED -> setState(PlaybackStateCompat.STATE_ERROR)
                        }
                    }
                }
                mediaId.startsWith("radio_") -> {
                    queue = loadRadioStations()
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
            if (p != null && p.playbackState == Player.STATE_READY) {
                if (requestFocus()) p.play()
            } else if (currentTrack != null && index >= 0) {
                playIndex(index)
            } else if (queue.isNotEmpty()) {
                playIndex(if (index >= 0) index else 0)
            }
        }

        override fun onPause() {
            player?.pause()
            setState(PlaybackStateCompat.STATE_PAUSED)
        }

        override fun onSkipToNext() = next(1)
        override fun onSkipToPrevious() = next(-1)

        override fun onFastForward() {
            val position = player?.currentPosition ?: 0L
            onSeekTo(position + 10000L)
        }

        override fun onRewind() {
            val position = try { player?.currentPosition?.toLong() ?: 0L } catch (_: Exception) { 0L }
            onSeekTo((position - 10000L).coerceAtLeast(0L))
        }

        override fun onSeekTo(pos: Long) {
            try {
                player?.seekTo(pos.coerceAtLeast(0L))
                setState(if (player?.isPlaying == true) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED)
            } catch (_: Exception) { }
        }

        override fun onStop() {
            retryTask?.let { retryHandler.removeCallbacks(it) }
            retryTask = null
            retryCount = 0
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
        retryCount = 0
        retryTask?.let { retryHandler.removeCallbacks(it) }
        retryTask = null
        startTrack(track)
    }

    private fun startTrack(track: Track) {
        releasePlayer()
        if (!requestFocus()) {
            setState(PlaybackStateCompat.STATE_ERROR)
            return
        }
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
            player = ExoPlayer.Builder(this).build().apply {
                setAudioAttributes(
                    Media3AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    false
                )
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> setState(PlaybackStateCompat.STATE_BUFFERING)
                            Player.STATE_READY -> {
                                isPrepared = true
                                retryCount = 0
                                play()
                                setState(PlaybackStateCompat.STATE_PLAYING)
                            }
                            Player.STATE_ENDED -> setState(PlaybackStateCompat.STATE_STOPPED)
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        isPrepared = false
                        scheduleRetry(track)
                    }
                })
                setMediaItem(MediaItem.fromUri(track.uri))
                prepare()
            }
        } catch (_: Exception) {
            isPrepared = false
            scheduleRetry(track)
        }
    }

    private fun scheduleRetry(track: Track) {
        if (currentTrack?.id != track.id) return
        if (retryCount >= MAX_RADIO_RETRIES) {
            setState(PlaybackStateCompat.STATE_ERROR)
            return
        }
        retryCount++
        setState(PlaybackStateCompat.STATE_BUFFERING)
        val task = Runnable {
            if (currentTrack?.id == track.id) startTrack(track)
        }
        retryTask = task
        retryHandler.postDelayed(task, retryCount * 2000L)
    }

    private fun releasePlayer() {
        try { player?.release() } catch (_: Exception) { }
        player = null
        isPrepared = false
        focusRequest?.let {
            if (Build.VERSION.SDK_INT >= 26) audioManager.abandonAudioFocusRequest(it)
        }
        focusRequest = null
    }

    private fun requestFocus(): Boolean {
        if (Build.VERSION.SDK_INT >= 26) {
            if (focusRequest != null) return true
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
            val granted = audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            if (granted) focusRequest = req
            return granted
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
            player?.currentPosition ?: PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN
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
            } else if (state == PlaybackStateCompat.STATE_PAUSED ||
                state == PlaybackStateCompat.STATE_ERROR || state == PlaybackStateCompat.STATE_STOPPED) {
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
        const val RADIO_PREFS = "kuga_radio"
        const val RADIO_CUSTOM_KEY = "custom_stations"
        private const val MAX_RADIO_RETRIES = 3
        private const val ROOT = "kuga_root"
        private const val AA_ROOT = "kuga_aa_root"
        private const val OPEN_UI_ID = "kuga_open_ui"
        private const val GEARHEAD_PACKAGE = "com.google.android.projection.gearhead"
        private const val RADIO_FOLDER = "folder_radio"
        private const val MUSIC_FOLDER = "folder_music"
        private const val CHANNEL = "kuga_copper_media"
        private const val NOTIF_ID = 42
    }
}
