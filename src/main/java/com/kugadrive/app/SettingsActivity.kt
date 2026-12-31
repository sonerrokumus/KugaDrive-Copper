package com.kugadrive.app

import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kugadrive.app.Background.Slot

class SettingsActivity : AppCompatActivity() {

    /** null = tüm ekranlar */
    private var bekleyenHedef: Slot? = null

    private lateinit var btnAna: MaterialButton
    private lateinit var btnAyarlar: MaterialButton
    private lateinit var btnKilit: MaterialButton

    private val resimSec = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        val hedefler = bekleyenHedef?.let { listOf(it) } ?: Slot.values().toList()
        Thread {
            val ok = hedefler.all { Background.telefondanKaydet(this, it, uri) }
            runOnUiThread {
                Toast.makeText(this, if (ok) R.string.arka_plan_kaydedildi else R.string.arka_plan_hata, Toast.LENGTH_SHORT).show()
                yenile()
            }
        }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        btnAna = findViewById(R.id.btnAna)
        btnAyarlar = findViewById(R.id.btnAyarlar)
        btnKilit = findViewById(R.id.btnKilit)

        btnAna.setOnClickListener { sec(Slot.ANA, R.string.slot_ana) }
        btnAyarlar.setOnClickListener { sec(Slot.AYARLAR, R.string.slot_ayarlar) }
        btnKilit.setOnClickListener { sec(Slot.KILIT, R.string.slot_kilit) }
        findViewById<MaterialButton>(R.id.btnHepsi).setOnClickListener { sec(null, R.string.slot_hepsi) }
    }

    override fun onStart() {
        super.onStart()
        yenile()
    }

    private fun yenile() {
        Background.apply(this, findViewById<ImageView>(R.id.arkaPlan), Slot.AYARLAR)
        btnAna.text = "${getString(R.string.slot_ana)}: ${Background.aciklama(this, Slot.ANA)}"
        btnAyarlar.text = "${getString(R.string.slot_ayarlar)}: ${Background.aciklama(this, Slot.AYARLAR)}"
        btnKilit.text = "${getString(R.string.slot_kilit)}: ${Background.aciklama(this, Slot.KILIT)}"
    }

    /** hedef null ise seçim tüm ekranlara uygulanır. */
    private fun sec(hedef: Slot?, baslikId: Int) {
        val galeri = Background.galeri(this)
        val etiketler = ArrayList<String>()
        val islemler = ArrayList<() -> Unit>()

        fun uygula(deger: String) {
            (hedef?.let { listOf(it) } ?: Slot.values().toList()).forEach { Background.ayarla(this, it, deger) }
            yenile()
        }

        etiketler += getString(R.string.sec_otomatik)
        islemler += { uygula(Background.VARSAYILAN) }
        etiketler += getString(R.string.sec_rastgele)
        islemler += { uygula(Background.RASTGELE) }
        galeri.forEach { dosya ->
            etiketler += Background.gorunenAd(dosya)
            islemler += { uygula(Background.dosyaSecimi(dosya)) }
        }
        etiketler += getString(R.string.sec_telefon)
        islemler += { bekleyenHedef = hedef; resimSec.launch("image/*") }
        etiketler += getString(R.string.sec_duz)
        islemler += { uygula(Background.GRADYAN) }

        MaterialAlertDialogBuilder(this)
            .setTitle(baslikId)
            .setItems(etiketler.toTypedArray()) { _, i -> islemler[i]() }
            .show()
    }
}
