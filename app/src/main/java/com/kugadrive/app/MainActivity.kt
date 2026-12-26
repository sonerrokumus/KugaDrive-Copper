package com.kugadrive.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var hiz: TextView
    private lateinit var mesafe: TextView
    private lateinit var ortalama: TextView
    private lateinit var enYuksek: TextView

    private val izinIstegi =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            SpeedTracker.start(this)
        }

    private val guncelle: () -> Unit = {
        runOnUiThread {
            hiz.text = SpeedTracker.speedKmh.toInt().toString()
            mesafe.text = String.format(Locale.getDefault(), "%.1f km", SpeedTracker.distanceM / 1000f)
            ortalama.text = String.format(Locale.getDefault(), "%.0f km/h", SpeedTracker.averageKmh())
            enYuksek.text = String.format(Locale.getDefault(), "%.0f km/h", SpeedTracker.maxKmh)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        hiz = findViewById(R.id.hiz)
        mesafe = findViewById(R.id.mesafe)
        ortalama = findViewById(R.id.ortalama)
        enYuksek = findViewById(R.id.enYuksek)

findViewById<android.view.View>(R.id.btnAyarlar).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<android.view.View>(R.id.btnSifirla).setOnClickListener {
            SpeedTracker.reset()
        }

        val izinler = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) {
            izinler += Manifest.permission.READ_MEDIA_AUDIO
            izinler += Manifest.permission.POST_NOTIFICATIONS
        } else {
            izinler += Manifest.permission.READ_EXTERNAL_STORAGE
        }
        izinIstegi.launch(izinler.toTypedArray())
    }

    override fun onStart() {
        super.onStart()
        Background.apply(this, findViewById<ImageView>(R.id.arkaPlan), Background.Slot.ANA)
        SpeedTracker.addListener(guncelle)
        SpeedTracker.start(this)
        guncelle()
    }

    override fun onStop() {
        SpeedTracker.removeListener(guncelle)
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) SpeedTracker.stop(this)
        super.onDestroy()
    }
}
