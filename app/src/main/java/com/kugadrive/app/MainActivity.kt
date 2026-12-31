package com.kugadrive.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val copper = Color.rgb(196, 123, 75)
    private val background = Color.rgb(13, 16, 18)
    private val panel = Color.rgb(29, 34, 37)
    private val foreground = Color.rgb(245, 239, 232)
    private val muted = Color.rgb(166, 163, 158)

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

    private fun menuItem(label: String, compact: Boolean = false): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = if (compact) 9.5f else 11f
            setTextColor(this@MainActivity.foreground)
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
            val item = menuItem(label)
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

        val heroFrame = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(dp(2), dp(1), dp(2), dp(1))
        }
        val hero = ImageView(this).apply {
            setImageResource(R.drawable.kuga_copper_hero)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = false
            contentDescription = "Ford Kuga Copper Edition - aracın tamamı"
        }
        heroFrame.addView(hero, LinearLayout.LayoutParams(-1, -1))
        content.addView(heroFrame, LinearLayout.LayoutParams(-1, 0, 1f))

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
            val item = menuItem(label, compact = true).apply {
                setTextColor(copper)
            }
            bottomMenu.addView(item, LinearLayout.LayoutParams(0, dp(43), 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            })
        }
        content.addView(bottomMenu, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(content, LinearLayout.LayoutParams(0, -1, 1f))

        setContentView(root)
    }

    private fun openSection(label: String) {
        if (label == "AYARLAR") {
            startActivity(Intent(this, SettingsActivity::class.java))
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
        val back = menuItem("‹  ANA EKRANA DÖN").apply {
            setTextColor(copper)
            setOnClickListener { showHome() }
        }
        root.addView(back, LinearLayout.LayoutParams(dp(220), dp(48)))
        setContentView(root)
    }
}
