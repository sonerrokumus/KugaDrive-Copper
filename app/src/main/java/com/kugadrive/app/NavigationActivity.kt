package com.kugadrive.app

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class NavigationActivity : AppCompatActivity() {
    private val copper = Color.rgb(196, 123, 75)
    private val background = Color.rgb(13, 16, 18)
    private val panel = Color.rgb(29, 34, 37)
    private val foreground = Color.rgb(245, 239, 232)
    private val muted = Color.rgb(166, 163, 158)
    private lateinit var destination: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        buildScreen()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(14), dp(22), dp(14))
            setBackgroundColor(background)
        }
        root.addView(TextView(this).apply {
            text = "YOL TARİFİ"
            textSize = 25f
            setTextColor(copper)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(42)))
        root.addView(TextView(this).apply {
            text = "Gideceğin adresi veya yer adını yaz, kullanmak istediğin navigasyonu seç."
            textSize = 13f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(34)))
        destination = EditText(this).apply {
            hint = "Örn. İstanbul Havalimanı"
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            textSize = 17f
            setTextColor(foreground)
            setHintTextColor(muted)
            setPadding(dp(14), 0, dp(14), 0)
            background = GradientDrawable().apply {
                setColor(panel)
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), copper)
            }
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    NavigationLauncher.openGoogle(this@NavigationActivity, destination.text.toString())
                    true
                } else false
            }
        }
        root.addView(destination, LinearLayout.LayoutParams(-1, dp(54)).apply {
            topMargin = dp(8)
            bottomMargin = dp(12)
        })
        val choices = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        choices.addView(navButton("GOOGLE\nHARİTALAR") {
            NavigationLauncher.openGoogle(this, destination.text.toString())
        }, LinearLayout.LayoutParams(0, dp(76), 1f).apply { marginEnd = dp(6) })
        choices.addView(navButton("YANDEX\nHARİTALAR") {
            NavigationLauncher.openYandexMaps(this, destination.text.toString())
        }, LinearLayout.LayoutParams(0, dp(76), 1f).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        })
        choices.addView(navButton("YANDEX\nNAVİGASYON") {
            NavigationLauncher.openYandexNavigator(this, destination.text.toString())
        }, LinearLayout.LayoutParams(0, dp(76), 1f).apply { marginStart = dp(6) })
        root.addView(choices, LinearLayout.LayoutParams(-1, dp(82)))
        root.addView(TextView(this).apply {
            text = "Not: Yandex Navigasyon'a adresi otomatik aktarmak için Yandex'in uygulama erişim anahtarı gerekir. Anahtar olmadan uygulama açılır ve adres panoya kopyalanır."
            textSize = 10f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(navButton("‹  ANA EKRANA DÖN") { finish() },
            LinearLayout.LayoutParams(dp(230), dp(44)).apply { topMargin = dp(5) })
        setContentView(root)
    }

    private fun navButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(copper)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(panel)
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), copper)
            }
            setOnClickListener { action() }
        }
}
