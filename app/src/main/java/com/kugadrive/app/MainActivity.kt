package com.kugadrive.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val copper = Color.rgb(196, 123, 75)
    private val background = Color.rgb(17, 19, 21)
    private val panel = Color.rgb(34, 38, 41)
    private val text = Color.rgb(243, 237, 231)
    private val muted = Color.rgb(185, 181, 176)
    private lateinit var page: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun makeText(value: String, size: Float, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
    }

    private fun basePage(): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
        }
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(20))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        scroll.addView(page)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return root
    }

    private fun showHome() {
        val root = basePage()

        page.addView(makeText("KUGA COPPER EDITION", 25f, copper, true))
        page.addView(makeText("2017 FORD KUGA  •  YOLCULUĞA HOŞ GELDİN", 12f, muted).apply {
            setPadding(0, dp(5), 0, dp(10))
        })

        val hero = ImageView(this).apply {
            setImageResource(R.drawable.kuga_copper_hero)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Ford Kuga Copper Edition - aracın tamamı"
        }
        page.addView(hero, LinearLayout.LayoutParams(-1, dp(220)))

        page.addView(makeText("HIZLI ERİŞİM", 16f, text, true).apply {
            setPadding(0, dp(16), 0, dp(8))
        })

        addCardRow("YOUTUBE", "EKRAN YANSITMA")
        addCardRow("RADYO", "MEDYA")
        addCardRow("TELEFONU KULLAN", "WEB")
        addCardRow("YOL TARİFİ", "ARAÇ UYGULAMALARI")
        addCardRow("AYARLAR", "BAĞLANTI KONTROLÜ")

        val shortcuts = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(4))
        }
        listOf("EV", "İŞ", "BENZİNLİK", "OTOPARK").forEach { label ->
            val button = Button(this).apply {
                text = label
                textSize = 10f
                setTextColor(this@MainActivity.text)
                setBackgroundColor(panel)
                setOnClickListener { showSection(label, "Bu konum kısayolunun adres ve navigasyon bağlantısı sonraki aşamada eklenecek.") }
            }
            shortcuts.addView(button, LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                marginEnd = dp(3)
                marginStart = dp(3)
            })
        }
        page.addView(shortcuts)
        setContentView(root)
    }

    private fun addCardRow(first: String, second: String) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(first, second).forEach { label ->
            val card = TextView(this).apply {
                text = label
                textSize = 13f
                setTextColor(copper)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(8), dp(8), dp(8))
                setBackgroundColor(panel)
                setOnClickListener { openSection(label) }
            }
            row.addView(card, LinearLayout.LayoutParams(0, dp(62), 1f).apply {
                marginEnd = dp(5)
                marginStart = dp(5)
                bottomMargin = dp(8)
            })
        }
        page.addView(row)
    }

    private fun openSection(label: String) {
        if (label == "AYARLAR") {
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }
        val description = when (label) {
            "RADYO" -> "Radyo bölümü açıldı. İnternet radyoları ve SYNC radyo bağlantısı bir sonraki aşamada bu ekrana bağlanacak."
            "MEDYA" -> "Medya bölümü açıldı. Telefonda bulunan müzikler ve oynatma kontrolleri bir sonraki aşamada eklenecek."
            "YOUTUBE" -> "YouTube oynatıcı ve araç ekranı uyumluluğu burada yer alacak."
            "EKRAN YANSITMA" -> "Ekran yansıtma bağlantı ve izin kontrolleri burada yer alacak."
            "TELEFONU KULLAN" -> "Telefon uygulamaları ve Shizuku bağlantı seçenekleri burada yer alacak."
            "WEB" -> "Araç ekranına uygun web tarayıcısı burada yer alacak."
            "YOL TARİFİ" -> "Google Maps, Yandex Navigasyon ve kayıtlı konumlar burada yer alacak."
            "ARAÇ UYGULAMALARI" -> "Araç ekranında kullanılabilen uygulamalar burada listelenecek."
            "BAĞLANTI KONTROLÜ" -> "SYNC bağlantısı ve gerekli izinlerin durumu burada gösterilecek."
            else -> "Bu bölüm hazırlanıyor."
        }
        showSection(label, description)
    }

    private fun showSection(title: String, description: String) {
        val root = basePage()
        val back = Button(this).apply {
            text = "‹  ANA EKRANA DÖN"
            setTextColor(copper)
            setBackgroundColor(panel)
            setOnClickListener { showHome() }
        }
        page.addView(back)
        page.addView(makeText(title, 25f, copper, true).apply {
            setPadding(0, dp(22), 0, dp(12))
        })
        page.addView(makeText(description, 16f, text).apply {
            setPadding(dp(14), dp(16), dp(14), dp(16))
            setBackgroundColor(panel)
        })
        setContentView(root)
    }
}
