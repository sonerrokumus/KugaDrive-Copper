package com.kugadrive.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val copper = Color.rgb(196, 123, 75)
    private val background = Color.rgb(13, 16, 18)
    private val panel = Color.rgb(29, 34, 37)
    private val foreground = Color.rgb(245, 239, 232)
    private val muted = Color.rgb(166, 163, 158)
    private val clockHandler = Handler(Looper.getMainLooper())
    private var clockText: TextView? = null
    private var greetingText: TextView? = null
    private var heroImageView: ImageView? = null
    private val heroImageRequestCode = 4107
    private val clockUpdater = object : Runnable {
        override fun run() {
            val now = Date()
            val calendar = java.util.Calendar.getInstance().apply { time = now }
            val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
            greetingText?.text = when (hour) {
                in 5..10 -> "GÜNAYDIN"
                in 11..17 -> "İYİ GÜNLER"
                else -> "İYİ AKŞAMLAR"
            }
            clockText?.text = SimpleDateFormat("HH:mm\nEEEE, d MMMM yyyy", Locale("tr", "TR")).format(now)
            clockHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        showHome()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun roundedPanel(strokeColor: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(panel)
            cornerRadius = dp(8).toFloat()
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }

    private fun menuItem(label: String, icon: MenuGlyph, compact: Boolean = false): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = if (compact) 8.5f else 10.5f
            setTextColor(copper)
            setCompoundDrawablesRelativeWithIntrinsicBounds(null, MenuIconDrawable(icon, copper, dp(if (compact) 18 else 22)), null, null)
            compoundDrawablePadding = dp(3)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = roundedPanel()
            isAllCaps = false
            setPadding(dp(5), dp(4), dp(5), dp(4))
            isFocusable = true
            isClickable = true
            setOnClickListener { openSection(label) }
        }

    private fun showHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(this@MainActivity.background)
            setPadding(dp(7), dp(6), dp(7), dp(6))
        }

        // Sol dikey menü: en sık kullanılacak beş bölüm.
        val leftMenu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(2), dp(7), dp(2))
        }
        val brand = TextView(this).apply {
            text = "KUGA\nCOPPER"
            gravity = Gravity.CENTER
            textSize = 13f
            setTextColor(copper)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        }
        leftMenu.addView(brand, LinearLayout.LayoutParams(-1, dp(48)))

        listOf("RADYO", "MEDYA", "TELEFONU\nKULLAN", "YOL TARİFİ", "YOUTUBE").forEach { label ->
            val icon = when (label) {
                "RADYO" -> MenuGlyph.RADIO
                "MEDYA" -> MenuGlyph.MEDIA
                "TELEFONU\nKULLAN" -> MenuGlyph.PHONE
                "YOL TARİFİ" -> MenuGlyph.NAVIGATION
                else -> MenuGlyph.YOUTUBE
            }
            val item = menuItem(label, icon)
            leftMenu.addView(item, LinearLayout.LayoutParams(-1, 0, 1f).apply {
                bottomMargin = dp(6)
            })
        }
        root.addView(leftMenu, LinearLayout.LayoutParams(dp(116), -1))

        // Sağ alan: başlık, tam araç görseli ve alt yatay menü.
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
        }
        val title = TextView(this).apply {
            text = "KUGA COPPER EDITION"
            textSize = 16f
            setTextColor(copper)
            typeface = Typeface.DEFAULT_BOLD
        }
        header.addView(title, LinearLayout.LayoutParams(0, -1, 1f))
        header.addView(TextView(this).apply {
            text = "2017 FORD KUGA  •  YOLA HOŞ GELDİN"
            textSize = 9f
            setTextColor(muted)
            gravity = Gravity.CENTER_VERTICAL
        })
        content.addView(header, LinearLayout.LayoutParams(-1, dp(34)))

        val heroFrame = FrameLayout(this).apply {
            setPadding(dp(2), dp(1), dp(2), dp(1))
        }
        heroImageView = ImageView(this).apply {
            val savedImage = getSharedPreferences("kuga_dashboard", MODE_PRIVATE)
                .getString("hero_image_uri", null)
            if (savedImage != null) {
                try {
                    setImageURI(Uri.parse(savedImage))
                    if (drawable == null) setImageResource(R.drawable.kuga_copper_hero)
                } catch (_: Exception) {
                    setImageResource(R.drawable.kuga_copper_hero)
                }
            } else {
                setImageResource(R.drawable.kuga_copper_hero)
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            adjustViewBounds = false
            contentDescription = "Fotoğrafı değiştirmek için uzun basın"
            setOnLongClickListener {
                openHeroImagePicker()
                true
            }
        }
        val hero = heroImageView!!
        heroFrame.addView(hero, FrameLayout.LayoutParams(-1, -1))

        // Görselin sol üstünde zamana göre selamlama.
        greetingText = TextView(this).apply {
            textSize = 17f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(dp(4).toFloat(), 1f, 1f, Color.BLACK)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(0x660D1012)
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), copper)
            }
        }
        val greetingParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
            leftMargin = dp(14)
            topMargin = dp(12)
        }
        heroFrame.addView(greetingText, greetingParams)

        // Görselin sağ üstünde canlı saat, gün ve tarih.
        clockText = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.END
            setLineSpacing(0f, 1.05f)
            setShadowLayer(dp(4).toFloat(), 1f, 1f, Color.BLACK)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(0x660D1012)
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), copper)
            }
        }
        val clockParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
            rightMargin = dp(14)
            topMargin = dp(12)
        }
        heroFrame.addView(clockText, clockParams)
        content.addView(heroFrame, LinearLayout.LayoutParams(-1, 0, 1f))
        clockUpdater.run()

        // Alt yatay menü: diğer beş bölüm.
        val bottomMenu = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        listOf(
            "EKRAN YANSITMA",
            "WEB",
            "ARAÇ UYGULAMALARI",
            "AYARLAR",
            "BAĞLANTI KONTROLÜ"
        ).forEach { label ->
            val icon = when (label) {
                "EKRAN YANSITMA" -> MenuGlyph.MIRROR
                "WEB" -> MenuGlyph.WEB
                "ARAÇ UYGULAMALARI" -> MenuGlyph.APPS
                "AYARLAR" -> MenuGlyph.SETTINGS
                else -> MenuGlyph.CONNECTION
            }
            val item = menuItem(label, icon, compact = true)
            bottomMenu.addView(item, LinearLayout.LayoutParams(0, dp(43), 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            })
        }
        content.addView(bottomMenu, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(content, LinearLayout.LayoutParams(0, -1, 1f))

        setContentView(root)
    }

    private fun openHeroImagePicker() {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(picker, heroImageRequestCode)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != heroImageRequestCode || resultCode != RESULT_OK) return
        val resultData = data ?: return
        val uri = resultData.data ?: return
        try {
            val readFlag = resultData.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
            contentResolver.takePersistableUriPermission(uri, readFlag)
            getSharedPreferences("kuga_dashboard", MODE_PRIVATE).edit()
                .putString("hero_image_uri", uri.toString())
                .apply()
            heroImageView?.setImageURI(uri)
            Toast.makeText(this, "Kuga ana ekran fotoğrafı güncellendi", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Fotoğraf kaydedilemedi: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        clockHandler.removeCallbacks(clockUpdater)
        super.onDestroy()
    }

    private fun openSection(label: String) {
        if (label == "TELEFONU\nKULLAN") {
            startActivity(Intent(this, PhoneActivity::class.java))
            return
        }
        if (label == "MEDYA") {
            startActivity(Intent(this, MediaActivity::class.java))
            return
        }
        if (label == "RADYO") {
            startActivity(Intent(this, RadioActivity::class.java))
            return
        }
        if (label == "AYARLAR") {
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }
        if (label == "YOL TARİFİ") {
            startActivity(Intent(this, NavigationActivity::class.java))
            return
        }
        if (label == "YOUTUBE") {
            startActivity(Intent(this, YouTubeActivity::class.java))
            return
        }
        val description = when (label) {
            "RADYO" -> "İnternet radyoları ve SYNC radyo bağlantısı bu bölümde yer alacak."
            "MEDYA" -> "Telefondaki müzikler ve oynatma kontrolleri bu bölümde yer alacak."
            "YOUTUBE" -> "YouTube oynatıcı ve araç ekranı uyumluluğu burada yer alacak."
            "EKRAN YANSITMA" -> "Ekran yansıtma bağlantı ve izin kontrolleri burada yer alacak."
            "TELEFONU\nKULLAN" -> "Telefon uygulamaları ve Shizuku bağlantı seçenekleri burada yer alacak."
            "WEB" -> "Araç ekranına uygun web tarayıcısı burada yer alacak."
            "YOL TARİFİ" -> "Google Maps, Yandex Navigasyon ve kayıtlı konumlar burada yer alacak."
            "ARAÇ UYGULAMALARI" -> "Araç ekranında kullanılabilen uygulamalar burada listelenecek."
            "BAĞLANTI KONTROLÜ" -> "SYNC bağlantısı ve gerekli izinlerin durumu burada gösterilecek."
            else -> "Bu bölüm hazırlanıyor."
        }
        showSection(label.replace("\n", " "), description)
    }

    private fun showSection(title: String, description: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(20), dp(28), dp(20))
            setBackgroundColor(this@MainActivity.background)
        }
        val heading = TextView(this).apply {
            text = title
            textSize = 23f
            setTextColor(copper)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        root.addView(heading, LinearLayout.LayoutParams(-1, dp(58)))
        root.addView(TextView(this).apply {
            text = description
            textSize = 15f
            setTextColor(this@MainActivity.foreground)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(20))
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        val back = menuItem("‹  ANA EKRANA DÖN", MenuGlyph.SETTINGS).apply {
            setTextColor(copper)
            setOnClickListener { showHome() }
        }
        root.addView(back, LinearLayout.LayoutParams(dp(220), dp(48)))
        setContentView(root)
    }
}

 
private enum class MenuGlyph { RADIO, MEDIA, PHONE, NAVIGATION, YOUTUBE, MIRROR, WEB, APPS, SETTINGS, CONNECTION }

private class MenuIconDrawable(
    private val glyph: MenuGlyph,
    color: Int,
    private val sizePx: Int
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = sizePx / 12f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val rect = RectF()
    override fun getIntrinsicWidth() = sizePx
    override fun getIntrinsicHeight() = sizePx
    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(filter: android.graphics.ColorFilter?) { paint.colorFilter = filter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT

    override fun draw(canvas: Canvas) {
        val save = canvas.save()
        val b = bounds
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.scale(b.width() / 24f, b.height() / 24f)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = canvas.drawLine(x1, y1, x2, y2, paint)
        fun circle(x: Float, y: Float, radius: Float) = canvas.drawCircle(x, y, radius, paint)
        fun box(l: Float, t: Float, r: Float, bottom: Float, radius: Float = 2f) {
            rect.set(l, t, r, bottom); canvas.drawRoundRect(rect, radius, radius, paint)
        }
        when (glyph) {
            MenuGlyph.RADIO -> { box(4f,7f,20f,20f); line(7f,4f,17f,7f); line(7f,11f,17f,11f); circle(8f,16f,1.2f); circle(12f,16f,1.2f) }
            MenuGlyph.MEDIA -> { box(4f,3f,20f,21f); line(9f,3f,9f,21f); line(12f,8f,17f,8f); line(12f,12f,17f,12f); line(12f,16f,16f,16f) }
            MenuGlyph.PHONE -> {
                path.reset(); path.moveTo(7f,4f); path.quadTo(4f,6f,7f,12f); path.quadTo(11f,19f,18f,20f)
                path.lineTo(21f,17f); path.lineTo(16f,13f); path.lineTo(13f,16f); path.quadTo(9f,14f,8f,10f); path.lineTo(11f,7f); path.close()
                canvas.drawPath(path,paint)
            }
            MenuGlyph.NAVIGATION -> { path.reset(); path.moveTo(12f,2f); path.lineTo(20f,21f); path.lineTo(12f,16f); path.lineTo(4f,21f); path.close(); canvas.drawPath(path,paint); circle(12f,10f,2f) }
            MenuGlyph.YOUTUBE -> { box(2.5f,5f,21.5f,19f,4f); path.reset(); path.moveTo(10f,9f); path.lineTo(16f,12f); path.lineTo(10f,15f); path.close(); canvas.drawPath(path,paint) }
            MenuGlyph.MIRROR -> { box(2f,3f,22f,17f); line(8f,21f,16f,21f); line(12f,17f,12f,21f); line(5f,14f,9f,10f); line(9f,10f,12f,13f) }
            MenuGlyph.WEB -> { circle(12f,12f,9f); canvas.drawOval(RectF(8f,3f,16f,21f),paint); line(3.5f,9f,20.5f,9f); line(3.5f,15f,20.5f,15f) }
            MenuGlyph.APPS -> { box(3f,3f,10f,10f); box(14f,3f,21f,10f); box(3f,14f,10f,21f); box(14f,14f,21f,21f) }
            MenuGlyph.SETTINGS -> {
                circle(12f,12f,7f); circle(12f,12f,2.5f)
                for (a in 0..7) { val angle=a*Math.PI/4.0; line(12f+(8.5*kotlin.math.cos(angle)).toFloat(),12f+(8.5*kotlin.math.sin(angle)).toFloat(),12f+(10.5*kotlin.math.cos(angle)).toFloat(),12f+(10.5*kotlin.math.sin(angle)).toFloat()) }
            }
            MenuGlyph.CONNECTION -> { circle(5f,12f,2f); circle(19f,6f,2f); circle(19f,18f,2f); line(7f,11f,17f,7f); line(7f,13f,17f,17f) }
        }
        canvas.restoreToCount(save)
    }
}
