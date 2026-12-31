package com.kugadrive.app

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

// Kuga Copper phone UI; normal Android dialer remains the call handler.
class PhoneActivity : AppCompatActivity() {
    private val bg = Color.rgb(12, 14, 16)
    private val panel = Color.rgb(27, 31, 34)
    private val copper = Color.rgb(196, 123, 75)
    private val white = Color.rgb(244, 239, 233)
    private val muted = Color.rgb(169, 166, 160)
    private lateinit var list: LinearLayout
    private lateinit var number: EditText
    private var page = "TUŞ TAKIMI"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        buildUi()
        requestPhonePermissions()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun card() = GradientDrawable().apply {
        setColor(panel); cornerRadius = dp(8).toFloat(); setStroke(dp(1), 0xFF49372D.toInt())
    }
    private fun label(value: String, size: Float = 14f, color: Int = white) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER_VERTICAL
    }
    private fun button(value: String, action: () -> Unit) = TextView(this).apply {
        text = value; textSize = 14f; gravity = Gravity.CENTER; setTextColor(copper)
        typeface = Typeface.DEFAULT_BOLD; background = card(); isClickable = true; isFocusable = true
        setOnClickListener { action() }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(dp(10), dp(8), dp(10), dp(8)); setBackgroundColor(bg)
        }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, dp(8), 0) }
        left.addView(label("KUGA\nCOPPER", 16f, copper), LinearLayout.LayoutParams(-1, dp(54)))
        listOf("TUŞ TAKIMI", "SON ARAMALAR", "REHBER").forEach { tab ->
            val b = button(tab) { page = tab; renderPage() }
            left.addView(b, LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = dp(7) })
        }
        root.addView(left, LinearLayout.LayoutParams(dp(142), -1))

        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), 0, 0, 0) }
        right.addView(label("TELEFON", 22f, copper), LinearLayout.LayoutParams(-1, dp(38)))
        number = EditText(this).apply {
            hint = "Telefon numarası"; setHintTextColor(muted); setTextColor(white); textSize = 21f
            isSingleLine = true; inputType = android.text.InputType.TYPE_CLASS_PHONE
            background = card(); setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        right.addView(number, LinearLayout.LayoutParams(-1, dp(48)))
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this); scroll.addView(list)
        right.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(right, LinearLayout.LayoutParams(0, -1, 1f))
        setContentView(root)
        renderPage()
    }

    private fun renderPage() {
        list.removeAllViews()
        when (page) {
            "TUŞ TAKIMI" -> {
                val keys = listOf("1","2","3","4","5","6","7","8","9","*","0","#")
                for (r in 0..3) {
                    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    for (c in 0..2) {
                        val key = keys[r * 3 + c]
                        row.addView(button(key) { number.append(key) },
                            LinearLayout.LayoutParams(0, dp(45), 1f).apply { setMargins(dp(4), dp(3), dp(4), dp(3)) })
                    }
                    list.addView(row)
                }
                val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                actions.addView(button("SİL") {
                    val s = number.text
                    if (s.isNotEmpty()) number.setText(s.substring(0, s.length - 1))
                    number.setSelection(number.text.length)
                }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
                actions.addView(button("ARA  ☎") { dial(number.text.toString()) },
                    LinearLayout.LayoutParams(0, dp(48), 2f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
                list.addView(actions)
            }
            "SON ARAMALAR" -> loadRecentCalls()
            else -> loadContacts()
        }
    }

    private fun requestPhonePermissions() {
        val missing = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG)
            .filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 71)
        else renderPage()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 71) renderPage()
    }

    private fun loadContacts() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            addRow("Rehber izni verilmedi", "Ayarlar üzerinden rehber izni verebilirsin."); return
        }
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER)
        contentResolver.query(uri, projection, null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC")?.use { c ->
            while (c.moveToNext()) addRow(c.getString(0) ?: "İsimsiz kişi", c.getString(1) ?: "") {
                number.setText(c.getString(1) ?: "")
                number.setSelection(number.text.length)
                dial(number.text.toString())
            }
        }
        if (list.childCount == 0) addRow("Rehber boş", "Telefonda kayıtlı kişi bulunamadı.")
    }

    private fun loadRecentCalls() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            addRow("Arama geçmişi izni verilmedi", "İzin vermeden son aramalar gösterilemez."); return
        }
        val projection = arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE)
        contentResolver.query(CallLog.Calls.CONTENT_URI, projection, null, null, CallLog.Calls.DATE + " DESC")?.use { c ->
            var count = 0
            while (c.moveToNext() && count < 60) {
                val name = c.getString(0) ?: c.getString(1) ?: "Bilinmeyen"
                val phone = c.getString(1) ?: ""
                val type = when (c.getInt(2)) {
                    CallLog.Calls.INCOMING_TYPE -> "Gelen"
                    CallLog.Calls.OUTGOING_TYPE -> "Giden"
                    CallLog.Calls.MISSED_TYPE -> "Cevapsız"
                    else -> "Arama"
                }
                addRow(name, "$type  •  $phone") { dial(phone) }
                count++
            }
            if (count == 0) addRow("Son arama yok", "Arama geçmişi boş.")
        }
    }

    private fun addRow(title: String, subtitle: String, click: (() -> Unit)? = null) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = card(); setPadding(dp(12), dp(7), dp(12), dp(7))
            if (click != null) { isClickable = true; setOnClickListener { click() } }
        }
        row.addView(label(title, 15f, copper))
        row.addView(label(subtitle, 12f, muted))
        list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
    }

    private fun dial(value: String) {
        val clean = value.trim()
        if (clean.isEmpty()) {
            Toast.makeText(this, "Önce numara seç", Toast.LENGTH_SHORT).show(); return
        }
        try { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(clean)))) }
        catch (_: Exception) { Toast.makeText(this, "Telefon uygulaması açılamadı", Toast.LENGTH_SHORT).show() }
    }
}
