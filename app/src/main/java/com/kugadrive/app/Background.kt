package com.kugadrive.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.ImageView
import java.io.File
import java.util.Locale

/**
 * Ekranların arka plan resimleri.
 * Her ekranın (Slot) ayrı bir seçimi vardır:
 *  - VARSAYILAN: assets/arka_planlar içinden o ekrana atanmış resim
 *  - RASTGELE:   her açılışta galeriden rastgele bir resim
 *  - dosya:<ad>: galeriden seçilen resim
 *  - OZEL:       telefondan seçilip kaydedilen resim
 *  - GRADYAN:    düz bakır-kahve geçiş
 */
object Background {

    enum class Slot(val key: String, val varsayilanSira: Int) {
        ANA("ana", 0),
        AYARLAR("ayarlar", 2),
        KILIT("kilit", 1)
    }

    const val VARSAYILAN = "varsayilan"
    const val RASTGELE = "rastgele"
    const val OZEL = "ozel"
    const val GRADYAN = "gradyan"
    private const val DOSYA = "dosya:"
    private const val KLASOR = "arka_planlar"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("kuga", Context.MODE_PRIVATE)

    private fun sample(w: Int, h: Int) = maxOf(1, maxOf(w, h) / 2000)

    private fun decode(src: ImageDecoder.Source): Bitmap =
        ImageDecoder.decodeBitmap(src) { d, info, _ ->
            d.setTargetSampleSize(sample(info.size.width, info.size.height))
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }

    /** assets/arka_planlar içindeki resim dosyaları. */
    fun galeri(ctx: Context): List<String> =
        (ctx.assets.list(KLASOR) ?: emptyArray())
            .filter { it.lowercase(Locale.ROOT).let { n -> n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp") } }
            .sorted()

    private val guzelAd = mapOf(
        "bogaz_yagmur" to "Boğaz yağmur",
        "kar_orman" to "Karlı orman",
        "sonbahar_orman" to "Sonbahar ormanı",
        "kar_istasyon" to "Karlı istasyon",
        "kopru_firtina" to "Köprü fırtına"
    )

    /** "01_bogaz_yagmur.jpg" -> "Boğaz yağmur" (bilinmeyen dosya adı okunur hale getirilir) */
    fun gorunenAd(dosya: String): String {
        val ad = dosya.substringBeforeLast('.').replace(Regex("^\\d+_"), "")
        return guzelAd[ad] ?: ad.replace('_', ' ').replaceFirstChar { it.titlecase(Locale("tr")) }
    }

    fun secim(ctx: Context, slot: Slot): String = prefs(ctx).getString(slot.key, VARSAYILAN) ?: VARSAYILAN

    fun ayarla(ctx: Context, slot: Slot, deger: String) {
        prefs(ctx).edit().putString(slot.key, deger).apply()
    }

    /** Ayarlar ekranında gösterilecek kısa açıklama. */
    fun aciklama(ctx: Context, slot: Slot): String {
        val s = secim(ctx, slot)
        return when {
            s == RASTGELE -> ctx.getString(R.string.sec_rastgele)
            s == OZEL -> ctx.getString(R.string.sec_telefon_resmi)
            s == GRADYAN -> ctx.getString(R.string.sec_duz)
            s.startsWith(DOSYA) -> gorunenAd(s.removePrefix(DOSYA))
            else -> ctx.getString(R.string.sec_otomatik)
        }
    }

    fun apply(ctx: Context, view: ImageView, slot: Slot) {
        val bmp = try { yukle(ctx, slot) } catch (_: Exception) { null }
        if (bmp != null) view.setImageBitmap(bmp) else view.setImageResource(R.drawable.arka_plan_varsayilan)
    }

    private fun yukle(ctx: Context, slot: Slot): Bitmap? {
        val liste = galeri(ctx)
        val s = secim(ctx, slot)
        fun asset(ad: String) = decode(ImageDecoder.createSource(ctx.assets, "$KLASOR/$ad"))
        fun otomatik() = liste.takeIf { it.isNotEmpty() }?.let { asset(it[slot.varsayilanSira % it.size]) }
        return when {
            s == GRADYAN -> null
            s == RASTGELE -> liste.randomOrNull()?.let { asset(it) }
            s == OZEL -> {
                val f = File(ctx.filesDir, "arka_${slot.key}.jpg")
                if (f.exists()) decode(ImageDecoder.createSource(f)) else otomatik()
            }
            s.startsWith(DOSYA) -> {
                val ad = s.removePrefix(DOSYA)
                if (ad in liste) asset(ad) else otomatik()
            }
            else -> otomatik()
        }
    }

    /** Telefondan seçilen resmi bu ekran için kaydeder. */
    fun telefondanKaydet(ctx: Context, slot: Slot, uri: Uri): Boolean = try {
        val bmp = decode(ImageDecoder.createSource(ctx.contentResolver, uri))
        File(ctx.filesDir, "arka_${slot.key}.jpg").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        ayarla(ctx, slot, OZEL)
        true
    } catch (e: Exception) {
        false
    }

    fun dosyaSecimi(ad: String) = DOSYA + ad
}
