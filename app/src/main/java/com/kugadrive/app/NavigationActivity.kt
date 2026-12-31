package com.kugadrive.app

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class NavigationActivity : AppCompatActivity() {
    private val copperColor = Color.rgb(196, 123, 75)
    private val screenBgColor = Color.rgb(13, 16, 18)
    private val panelBgColor = Color.rgb(29, 34, 37)
    private val primaryTextColor = Color.rgb(245, 239, 232)
    private val mutedTextColor = Color.rgb(166, 163, 158)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        buildScreen()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(14), dp(22), dp(14))
            setBackgroundColor(screenBgColor)
        }
        root.addView(TextView(this).apply {
            text = "YOL TARİFİ"
            textSize = 25f
            setTextColor(copperColor)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(42)))
        root.addView(TextView(this).apply {
            text = "Önce kullanmak istediğin navigasyon uygulamasını seç."
            textSize = 14f
            setTextColor(mutedTextColor)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(42)))

        val choices = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        choices.addView(navButton("GOOGLE\nHARİTALAR") {
            NavigationLauncher.openGoogle(this@NavigationActivity)
        }, LinearLayout.LayoutParams(0, dp(82), 1f).apply { marginEnd = dp(6) })
        choices.addView(navButton("YANDEX\nHARİTALAR") {
            NavigationLauncher.openYandexMaps(this@NavigationActivity)
        }, LinearLayout.LayoutParams(0, dp(82), 1f).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        })
        choices.addView(navButton("YANDEX\nNAVİGASYON") {
            NavigationLauncher.openYandexNavigator(this@NavigationActivity)
        }, LinearLayout.LayoutParams(0, dp(82), 1f).apply { marginStart = dp(6) })
        root.addView(choices, LinearLayout.LayoutParams(-1, dp(90)))

        root.addView(TextView(this).apply {
            text = "Uygulama açıldıktan sonra gideceğin adresi kendi arama alanına yazabilirsin."
            textSize = 12f
            setTextColor(primaryTextColor)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }, LinearLayout.LayoutParams(-1, dp(48)))

        root.addView(navButton("‹  ANA EKRANA DÖN") { finish() },
            LinearLayout.LayoutParams(dp(230), dp(44)).apply { topMargin = dp(8) })
        setContentView(root)
    }

    private fun makePanelDrawable(): GradientDrawable = GradientDrawable().apply {
        setColor(panelBgColor)
        cornerRadius = dp(8).toFloat()
        setStroke(dp(1), copperColor)
    }

    private fun navButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(copperColor)
            typeface = Typeface.DEFAULT_BOLD
            setBackground(makePanelDrawable())
            setOnClickListener { action() }
        }
}
