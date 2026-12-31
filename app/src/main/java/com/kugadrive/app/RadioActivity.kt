package com.kugadrive.app

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.PlaybackStateCompat
import org.json.JSONArray
import org.json.JSONObject

class RadioActivity : AppCompatActivity() {
    private val bg = Color.rgb(11, 12, 14)
    private val panel = Color.rgb(19, 21, 24)
    private val panelAlt = Color.rgb(31, 33, 38)
    private val copper = Color.rgb(196, 123, 75)
    private val text = Color.rgb(244, 244, 245)
    private val muted = Color.rgb(169, 173, 180)

    private var browser: MediaBrowserCompat? = null
    private var controller: MediaControllerCompat? = null
    private var stationList: LinearLayout? = null
    private var stationTitle: TextView? = null
    private var stationSubtitle: TextView? = null
    private var status: TextView? = null
    private var playButton: TextView? = null
    private var selectedId: String? = null

    private val controllerCallback = object : MediaControllerCompat.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadataCompat?) {
            showMetadata(metadata)
        }

        override fun onPlaybackStateChanged(state: PlaybackStateCompat?) {
            showPlaybackState(state)
        }
    }

    private val subscriptionCallback = object : MediaBrowserCompat.SubscriptionCallback() {
        override fun onChildrenLoaded(parentId: String, children: List<MediaBrowserCompat.MediaItem>) {
            renderStations(children)
        }

        override fun onError(parentId: String) {
            showListMessage("Radyo istasyonları yüklenemedi.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        buildScreen()
        connectBrowser()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, stroke: Int = Color.TRANSPARENT, radius: Int = 16): GradientDrawable =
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

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(bg)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }

        val library = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 0xFF2A2D33.toInt())
            setPadding(dp(14), dp(12), dp(10), dp(10))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        header.addView(label("CANLI RADYO", 18f, copper, true))
        header.addView(label("İSTASYONLAR", 10f, muted))
        library.addView(header, LinearLayout.LayoutParams(-1, dp(44)))

        val scroll = ScrollView(this).apply { isFillViewport = true }
        stationList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(7), 0, dp(7))
        }
        scroll.addView(stationList)
        library.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val add = action("＋  YAYIN EKLE", false) { showAddStationDialog() }
        library.addView(add, LinearLayout.LayoutParams(-1, dp(46)))
        root.addView(library, LinearLayout.LayoutParams(0, -1, 0.42f))

        val playerPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 0xFF2A2D33.toInt())
            setPadding(dp(18), dp(14), dp(18), dp(12))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(label("KUGA COPPER  /  RADYO", 13f, copper, true),
            LinearLayout.LayoutParams(0, dp(28), 1f))
        status = label("HAZIR", 10f, muted, true)
        top.addView(status)
        playerPanel.addView(top)

        val now = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        }
        val radioDisc = TextView(this).apply {
            text = "FM"
            textSize = 42f
            gravity = Gravity.CENTER
            setTextColor(copper)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF35302B.toInt(), 0xFF17191C.toInt())
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), copper)
            }
            val p = LinearLayout.LayoutParams(dp(166), dp(166))
            p.marginEnd = dp(24)
            now.addView(this, p)
        }
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        stationTitle = label("Henüz istasyon seçilmedi", 24f, text, true)
        stationSubtitle = label("Soldaki listeden bir radyo seç", 14f, muted)
        details.addView(stationTitle)
        details.addView(stationSubtitle)
        details.addView(label("İNTERNET ÜZERİNDEN CANLI YAYIN", 10f, copper, true).apply {
            setPadding(0, dp(8), 0, 0)
        })
        now.addView(details, LinearLayout.LayoutParams(0, -1, 1f))
        playerPanel.addView(now, LinearLayout.LayoutParams(-1, 0, 1f))

        val transport = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        transport.addView(action("|◀", false) {
            controller?.transportControls?.skipToPrevious()
        }, LinearLayout.LayoutParams(0, dp(54), 1f).apply { marginEnd = dp(7) })
        playButton = action("▶", true) { togglePlayback() }
        transport.addView(playButton, LinearLayout.LayoutParams(0, dp(60), 1.25f).apply {
            marginStart = dp(7)
            marginEnd = dp(7)
        })
        transport.addView(action("▶|", false) {
            controller?.transportControls?.skipToNext()
        }, LinearLayout.LayoutParams(0, dp(54), 1f).apply { marginStart = dp(7) })
        playerPanel.addView(transport)

        val stop = action("DURDUR", false) {
            controller?.transportControls?.stop()
        }
        playerPanel.addView(stop, LinearLayout.LayoutParams(-1, dp(42)).apply {
            topMargin = dp(8)
        })
        playerPanel.addView(label("CANLI YAYIN  •  İNTERNET BAĞLANTISI GEREKLİ", 9f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        })
        root.addView(playerPanel, LinearLayout.LayoutParams(0, -1, 0.58f))
        setContentView(root)
    }

    private fun action(value: String, primary: Boolean, click: () -> Unit): TextView =
        TextView(this).apply {
            text = value
            textSize = if (primary) 22f else 14f
            gravity = Gravity.CENTER
            setTextColor(if (primary) bg else copper)
            background = rounded(if (primary) copper else panelAlt,
                if (primary) copper else 0xFF343840.toInt(), 28)
            isClickable = true
            isFocusable = true
            setOnClickListener { click() }
        }

    private fun connectBrowser() {
        browser = MediaBrowserCompat(
            this,
            ComponentName(this, KugaMediaService::class.java),
            object : MediaBrowserCompat.ConnectionCallback() {
                override fun onConnected() {
                    try {
                        val b = browser ?: return
                        controller = MediaControllerCompat(this@RadioActivity, b.sessionToken)
                        MediaControllerCompat.setMediaController(this@RadioActivity, controller)
                        controller?.registerCallback(controllerCallback)
                        controller?.metadata?.let { showMetadata(it) }
                        controller?.playbackState?.let { showPlaybackState(it) }
                        refreshStations()
                    } catch (_: Exception) {
                        showListMessage("Medya servisine bağlanılamadı.")
                    }
                }

                override fun onConnectionFailed() {
                    status?.text = "BAĞLANTI YOK"
                    showListMessage("Radyo servisine bağlanılamadı. Uygulamayı yeniden açın.")
                }
            },
            null
        )
        browser?.connect()
    }

    private fun refreshStations() {
        val b = browser ?: return
        if (!b.isConnected) return
        b.unsubscribe(RADIO_FOLDER)
        b.subscribe(RADIO_FOLDER, subscriptionCallback)
    }

    private fun renderStations(children: List<MediaBrowserCompat.MediaItem>) {
        val container = stationList ?: return
        container.removeAllViews()
        if (children.isEmpty()) {
            showListMessage("Henüz radyo istasyonu yok.")
            return
        }
        children.forEach { item ->
            val description = item.description
            val id = item.mediaId ?: return@forEach
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(
                    if (id == selectedId) 0xFF3A2B22.toInt() else panelAlt,
                    if (id == selectedId) copper else 0xFF343840.toInt(), 12
                )
                setPadding(dp(10), dp(9), dp(8), dp(9))
                isClickable = true
                isFocusable = true
            }
            val icon = TextView(this).apply {
                text = "FM"
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(copper)
                typeface = Typeface.DEFAULT_BOLD
                background = rounded(0xFF17191C.toInt(), 0xFF4C3A2D.toInt(), 8)
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)).apply {
                marginEnd = dp(10)
            })
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(label(description.title?.toString() ?: "Radyo", 14f, text, true))
            texts.addView(label(description.subtitle?.toString() ?: "Canlı yayın", 10f, muted))
            row.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
            row.setOnClickListener {
                selectedId = id
                controller?.transportControls?.playFromMediaId(id, null)
                renderStations(children)
            }
            if (id.startsWith("radio_custom_")) {
                row.setOnLongClickListener {
                    confirmRemoveStation(id, description.title?.toString() ?: "Bu yayın")
                    true
                }
            }
            container.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(7)
            })
        }
    }

    private fun showMetadata(metadata: MediaMetadataCompat?) {
        if (metadata == null) return
        selectedId = metadata.getString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID)
        stationTitle?.text = metadata.getText(MediaMetadataCompat.METADATA_KEY_TITLE) ?: "Radyo"
        stationSubtitle?.text = metadata.getText(MediaMetadataCompat.METADATA_KEY_ARTIST) ?: "Canlı yayın"
        browser?.let {
            if (it.isConnected) refreshStations()
        }
    }

    private fun showPlaybackState(state: PlaybackStateCompat?) {
        val value = state?.state
        status?.text = when (value) {
            PlaybackStateCompat.STATE_BUFFERING, PlaybackStateCompat.STATE_CONNECTING -> "BAĞLANIYOR"
            PlaybackStateCompat.STATE_PLAYING -> "CANLI YAYIN"
            PlaybackStateCompat.STATE_PAUSED -> "DURAKLATILDI"
            PlaybackStateCompat.STATE_ERROR -> "YAYIN HATASI"
            PlaybackStateCompat.STATE_STOPPED -> "DURDURULDU"
            else -> "HAZIR"
        }
        playButton?.text = if (value == PlaybackStateCompat.STATE_PLAYING) "❚❚" else "▶"
    }

    private fun togglePlayback() {
        val c = controller ?: return
        val state = c.playbackState?.state
        if (state == PlaybackStateCompat.STATE_PLAYING) {
            c.transportControls.pause()
        } else if (state == PlaybackStateCompat.STATE_ERROR || state == PlaybackStateCompat.STATE_STOPPED) {
            val id = selectedId ?: return
            c.transportControls.playFromMediaId(id, null)
        } else {
            c.transportControls.play()
        }
    }

    private fun showListMessage(message: String) {
        stationList?.removeAllViews()
        stationList?.addView(label(message, 13f, muted).apply {
            setPadding(dp(8), dp(18), dp(8), dp(18))
        })
    }

    private fun showAddStationDialog() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val name = EditText(this).apply {
            hint = "Radyo adı"
            isSingleLine = true
            setTextColor(this@RadioActivity.text)
            setHintTextColor(muted)
        }
        val url = EditText(this).apply {
            hint = "Yayın adresi (https://...)"
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setTextColor(this@RadioActivity.text)
            setHintTextColor(muted)
        }
        form.addView(name, LinearLayout.LayoutParams(-1, dp(52)))
        form.addView(url, LinearLayout.LayoutParams(-1, dp(58)))
        AlertDialog.Builder(this)
            .setTitle("YENİ RADYO EKLE")
            .setView(form)
            .setNegativeButton("VAZGEÇ", null)
            .setPositiveButton("KAYDET") { _, _ ->
                val stationName = name.text.toString().trim()
                val streamUrl = url.text.toString().trim()
                val uri = runCatching { Uri.parse(streamUrl) }.getOrNull()
                if (stationName.isEmpty() || uri == null ||
                    (uri.scheme != "https" && uri.scheme != "http") || uri.host.isNullOrBlank()
                ) {
                    Toast.makeText(this, "Radyo adı ve geçerli http/https yayın adresi girin.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val prefs = getSharedPreferences(KugaMediaService.RADIO_PREFS, MODE_PRIVATE)
                val stations = runCatching {
                    JSONArray(prefs.getString(KugaMediaService.RADIO_CUSTOM_KEY, "[]"))
                }.getOrDefault(JSONArray())
                stations.put(JSONObject()
                    .put("id", "radio_custom_" + System.currentTimeMillis())
                    .put("name", stationName)
                    .put("url", streamUrl))
                prefs.edit().putString(KugaMediaService.RADIO_CUSTOM_KEY, stations.toString()).apply()
                refreshStations()
                Toast.makeText(this, "Radyo eklendi.", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun confirmRemoveStation(id: String, name: String) {
        AlertDialog.Builder(this)
            .setTitle("RADYOYU KALDIR")
            .setMessage(name + " listesinden kaldırılsın mı?")
            .setNegativeButton("VAZGEÇ", null)
            .setPositiveButton("KALDIR") { _, _ ->
                val prefs = getSharedPreferences(KugaMediaService.RADIO_PREFS, MODE_PRIVATE)
                val old = runCatching {
                    JSONArray(prefs.getString(KugaMediaService.RADIO_CUSTOM_KEY, "[]"))
                }.getOrDefault(JSONArray())
                val updated = JSONArray()
                for (i in 0 until old.length()) {
                    val item = old.optJSONObject(i) ?: continue
                    if (item.optString("id") != id) updated.put(item)
                }
                prefs.edit().putString(KugaMediaService.RADIO_CUSTOM_KEY, updated.toString()).apply()
                if (selectedId == id) {
                    controller?.transportControls?.stop()
                    selectedId = null
                }
                refreshStations()
            }
            .show()
    }

    override fun onDestroy() {
        try {
            controller?.unregisterCallback(controllerCallback)
            MediaControllerCompat.setMediaController(this, null)
            browser?.disconnect()
        } catch (_: Exception) { }
        super.onDestroy()
    }

    companion object {
        private const val RADIO_FOLDER = "folder_radio"
    }
}
