package com.kugadrive.app

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.PlaybackStateCompat

class MediaActivity : AppCompatActivity() {
    private val bg = Color.rgb(11, 12, 14)
    private val panel = Color.rgb(19, 21, 24)
    private val panelAlt = Color.rgb(31, 33, 38)
    private val copper = Color.rgb(196, 123, 75)
    private val text = Color.rgb(244, 244, 245)
    private val muted = Color.rgb(169, 173, 180)

    private var browser: MediaBrowserCompat? = null
    private var controller: MediaControllerCompat? = null
    private var list: LinearLayout? = null
    private var cover: ImageView? = null
    private var title: TextView? = null
    private var artist: TextView? = null
    private var status: TextView? = null
    private var playPause: TextView? = null
    private var seek: SeekBar? = null
    private var elapsed: TextView? = null
    private var total: TextView? = null
    private var seeking = false
    private val handler = Handler(Looper.getMainLooper())

    private val progressTask = object : Runnable {
        override fun run() {
            updateProgress()
            handler.postDelayed(this, 700L)
        }
    }

    private val controllerCallback = object : MediaControllerCompat.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadataCompat?) {
            showMetadata(metadata)
        }
        override fun onPlaybackStateChanged(state: PlaybackStateCompat?) {
            showPlaybackState(state)
            updateProgress()
        }
    }

    private val subscriptionCallback = object : MediaBrowserCompat.SubscriptionCallback() {
        override fun onChildrenLoaded(parentId: String, children: List<MediaBrowserCompat.MediaItem>) {
            renderTracks(children)
        }
        override fun onError(parentId: String) {
            showEmpty("Müzik listesi yüklenemedi.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        buildScreen()
        handler.post(progressTask)
        if (hasAudioPermission()) connectBrowser() else requestAudioPermission()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, stroke: Int = Color.TRANSPARENT, radius: Int = 18): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }

    private fun action(value: String, primary: Boolean = false, click: () -> Unit): TextView =
        TextView(this).apply {
            text = value
            textSize = if (primary) 22f else 17f
            gravity = Gravity.CENTER
            setTextColor(if (primary) bg else copper)
            background = rounded(if (primary) copper else panelAlt, if (primary) copper else 0xFF343840.toInt(), 30)
            isClickable = true
            isFocusable = true
            setOnClickListener { click() }
        }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(bg)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }

        val library = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 0xFF2A2D33.toInt(), 18)
            setPadding(dp(14), dp(12), dp(10), dp(10))
        }
        val libraryHeader = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        libraryHeader.addView(label("MÜZİK ARŞİVİ", 17f, copper, true))
        libraryHeader.addView(label("TELEFONDAKİ PARÇALAR", 9f, muted))
        library.addView(libraryHeader, LinearLayout.LayoutParams(-1, dp(42)))

        val scroll = ScrollView(this).apply { isFillViewport = true }
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        scroll.addView(list)
        library.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(library, LinearLayout.LayoutParams(0, -1, 0.40f))

        val playerPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 0xFF2A2D33.toInt(), 18)
            setPadding(dp(18), dp(14), dp(18), dp(12))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(label("KUGA COPPER  /  ŞİMDİ ÇALIYOR", 12f, copper, true),
            LinearLayout.LayoutParams(0, dp(28), 1f))
        status = label("HAZIR", 10f, muted, true)
        top.addView(status)
        playerPanel.addView(top)

        val now = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }
        cover = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(panelAlt, 0xFF3A3D43.toInt(), 16)
            setImageResource(android.R.drawable.ic_media_play)
            setColorFilter(copper)
            val p = LinearLayout.LayoutParams(dp(174), dp(174))
            p.marginEnd = dp(20)
            now.addView(this, p)
        }
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        title = label("Henüz parça seçilmedi", 23f, text, true)
        artist = label("Müzik arşivinden bir parça seç", 14f, muted)
        details.addView(title)
        details.addView(artist, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        details.addView(label("KUGA COPPER EDITION", 9f, copper, true),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })
        now.addView(details, LinearLayout.LayoutParams(0, -1, 1f))
        playerPanel.addView(now, LinearLayout.LayoutParams(-1, 0, 1f))

        val seekRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        elapsed = label("00:00", 10f, muted)
        total = label("00:00", 10f, muted)
        seekRow.addView(elapsed)
        seek = SeekBar(this).apply {
            progressTintList = android.content.res.ColorStateList.valueOf(copper)
            thumbTintList = android.content.res.ColorStateList.valueOf(copper)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(0xFF484B52.toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) elapsed?.text = formatTime(value.toLong() * 1000L)
                }
                override fun onStartTrackingTouch(bar: SeekBar?) { seeking = true }
                override fun onStopTrackingTouch(bar: SeekBar?) {
                    seeking = false
                    controller?.transportControls?.seekTo((bar?.progress ?: 0).toLong() * 1000L)
                }
            })
            seekRow.addView(this, LinearLayout.LayoutParams(0, dp(30), 1f).apply {
                marginStart = dp(10); marginEnd = dp(10)
            })
        }
        seekRow.addView(total)
        playerPanel.addView(seekRow, LinearLayout.LayoutParams(-1, dp(32)))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, dp(2))
        }
        fun addControl(text: String, primary: Boolean = false, weight: Float = 1f, click: () -> Unit): TextView {
            val control = action(text, primary, click)
            controls.addView(control, LinearLayout.LayoutParams(0, dp(if (primary) 54 else 46), weight).apply {
                marginStart = dp(5); marginEnd = dp(5)
            })
            return control
        }
        addControl("|◀") { controller?.transportControls?.skipToPrevious() }
        addControl("◀◀") { controller?.transportControls?.rewind() }
        playPause = addControl("▶", true, 1.25f) { togglePlayback() }
        addControl("▶▶") { controller?.transportControls?.fastForward() }
        addControl("▶|") { controller?.transportControls?.skipToNext() }
        playerPanel.addView(controls)
        root.addView(playerPanel, LinearLayout.LayoutParams(0, -1, 0.60f).apply { marginStart = dp(10) })
        setContentView(root)
    }

    private fun hasAudioPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
            else Manifest.permission.READ_EXTERNAL_STORAGE
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestAudioPermission() {
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
            else Manifest.permission.READ_EXTERNAL_STORAGE
        requestPermissions(arrayOf(permission), 5201)
        showEmpty("Müzik arşivini açmak için ses dosyalarına erişim izni ver.")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 5201 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) connectBrowser()
        else if (requestCode == 5201) showEmpty("İzin verilmedi. Müzik arşivi görüntülenemiyor.")
    }

    private fun connectBrowser() {
        if (browser != null) return
        browser = MediaBrowserCompat(this, ComponentName(this, KugaMediaService::class.java),
            object : MediaBrowserCompat.ConnectionCallback() {
                override fun onConnected() {
                    val b = browser ?: return
                    try {
                        controller = MediaControllerCompat(this@MediaActivity, b.sessionToken).also {
                            it.registerCallback(controllerCallback)
                            showMetadata(it.metadata)
                            showPlaybackState(it.playbackState)
                        }
                        b.subscribe("folder_music", subscriptionCallback)
                    } catch (e: Exception) {
                        showEmpty("Medya servisine bağlanılamadı.")
                    }
                }
                override fun onConnectionFailed() { showEmpty("Medya servisine bağlanılamadı.") }
            }, null)
        browser?.connect()
    }

    private fun renderTracks(children: MutableList<MediaBrowserCompat.MediaItem>) {
        val target = list ?: return
        target.removeAllViews()
        if (children.isEmpty()) {
            showEmpty("Telefonda müzik bulunamadı. Müzik dosyalarını cihaza kaydedip tekrar aç.")
            return
        }
        children.forEachIndexed { index, item ->
            val description = item.description
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(if (index % 2 == 0) panelAlt else panel, 0xFF292D33.toInt(), 12)
                setPadding(dp(12), dp(9), dp(10), dp(9))
                isClickable = true
                isFocusable = true
                setOnClickListener { controller?.transportControls?.playFromMediaId(item.mediaId, null) }
            }
            row.addView(label(description.title?.toString() ?: "Bilinmeyen parça", 13f, text, true))
            row.addView(label(description.subtitle?.toString() ?: "Bilinmeyen sanatçı", 10f, muted),
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
            target.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(6)
            })
        }
    }

    private fun showEmpty(message: String) {
        val target = list ?: return
        target.removeAllViews()
        target.addView(label(message, 12f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(22), dp(12), dp(22))
        }, LinearLayout.LayoutParams(-1, -2))
    }

    private fun showMetadata(metadata: MediaMetadataCompat?) {
        if (metadata == null) return
        title?.text = metadata.getString(MediaMetadataCompat.METADATA_KEY_TITLE) ?: "Bilinmeyen parça"
        artist?.text = metadata.getString(MediaMetadataCompat.METADATA_KEY_ARTIST) ?: "Bilinmeyen sanatçı"
        val art = metadata.getString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata.getString(MediaMetadataCompat.METADATA_KEY_ART_URI)
        if (!art.isNullOrBlank()) {
            try {
                cover?.setColorFilter(null)
                cover?.setImageURI(Uri.parse(art))
            } catch (_: Exception) { }
        }
        val duration = metadata.getLong(MediaMetadataCompat.METADATA_KEY_DURATION)
        total?.text = formatTime(duration)
        seek?.max = (duration / 1000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    private fun showPlaybackState(state: PlaybackStateCompat?) {
        val playing = state?.state == PlaybackStateCompat.STATE_PLAYING
        playPause?.text = if (playing) "❚❚" else "▶"
        status?.text = when (state?.state) {
            PlaybackStateCompat.STATE_PLAYING -> "ÇALIYOR"
            PlaybackStateCompat.STATE_PAUSED -> "DURAKLATILDI"
            PlaybackStateCompat.STATE_BUFFERING -> "YÜKLENİYOR"
            PlaybackStateCompat.STATE_ERROR -> "HATA"
            else -> "HAZIR"
        }
    }

    private fun updateProgress() {
        val state = controller?.playbackState ?: return
        if (seeking) return
        val metadata = controller?.metadata
        val duration = metadata?.getLong(MediaMetadataCompat.METADATA_KEY_DURATION) ?: 0L
        var position = state.position
        if (state.state == PlaybackStateCompat.STATE_PLAYING && state.lastPositionUpdateTime > 0L) {
            position += (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
        }
        if (duration > 0L) position = position.coerceAtMost(duration)
        seek?.max = (duration / 1000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        seek?.progress = (position / 1000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        elapsed?.text = formatTime(position)
        if (duration > 0L) total?.text = formatTime(duration)
    }

    private fun togglePlayback() {
        val controls = controller?.transportControls ?: return
        if (controller?.playbackState?.state == PlaybackStateCompat.STATE_PLAYING) controls.pause()
        else controls.play()
    }

    private fun formatTime(ms: Long): String {
        if (ms <= 0L) return "00:00"
        val seconds = ms / 1000L
        return String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60L, seconds % 60L)
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressTask)
        controller?.unregisterCallback(controllerCallback)
        browser?.let { try { it.disconnect() } catch (_: Exception) { } }
        super.onDestroy()
    }
}
