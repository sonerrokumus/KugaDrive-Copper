package com.kugadrive.app

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object NavigationLauncher {
    private const val GOOGLE_MAPS = "com.google.android.apps.maps"
    private const val YANDEX_MAPS = "ru.yandex.yandexmaps"
    private const val YANDEX_NAVIGATOR = "ru.yandex.yandexnavi"

    private fun launch(context: Context, intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    @JvmStatic
    fun openGoogle(context: Context, value: String) {
        val destination = value.trim()
        if (destination.isEmpty()) {
            Toast.makeText(activity, "Önce gideceğin adresi yaz.", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = Uri.parse("google.navigation:q=${Uri.encode(destination)}&mode=d")
        try {
            launch(context, Intent(Intent.ACTION_VIEW, uri).setPackage(GOOGLE_MAPS))
        } catch (_: ActivityNotFoundException) {
            val web = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destination)}&travelmode=driving")
            try { launch(context, Intent(Intent.ACTION_VIEW, web)) }
            catch (_: Exception) { Toast.makeText(activity, "Google Haritalar açılamadı.", Toast.LENGTH_LONG).show() }
        } catch (_: Exception) {
            Toast.makeText(activity, "Google Haritalar açılamadı.", Toast.LENGTH_LONG).show()
        }
    }

    @JvmStatic
    fun openYandexMaps(context: Context, value: String) {
        val destination = value.trim()
        if (destination.isEmpty()) {
            Toast.makeText(activity, "Önce gideceğin adresi yaz.", Toast.LENGTH_SHORT).show()
            return
        }
        val url = "https://yandex.com/maps/?rtext=~${Uri.encode(destination)}&rtt=auto"
        try {
            launch(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(YANDEX_MAPS))
        } catch (_: ActivityNotFoundException) {
            try { launch(context, Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            catch (_: Exception) { Toast.makeText(activity, "Yandex Haritalar açılamadı.", Toast.LENGTH_LONG).show() }
        } catch (_: Exception) {
            Toast.makeText(activity, "Yandex Haritalar açılamadı.", Toast.LENGTH_LONG).show()
        }
    }

    @JvmStatic
    fun openYandexNavigator(context: Context, value: String) {
        val destination = value.trim()
        if (destination.isEmpty()) {
            Toast.makeText(activity, "Önce gideceğin adresi yaz.", Toast.LENGTH_SHORT).show()
            return
        }
        // Yandex requires an access key to pass a search query/coordinates to Navigator.
        // Until a project key is configured, launch the app and copy the destination.
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Navigasyon hedefi", destination))
        try {
            launch(context, Intent(Intent.ACTION_VIEW, Uri.parse("yandexnavi://")).setPackage(YANDEX_NAVIGATOR))
            Toast.makeText(activity, "Adres kopyalandı. Yandex Navigasyon'da arama alanına yapıştır.", Toast.LENGTH_LONG).show()
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(activity, "Yandex Navigasyon yüklü değil. Adres panoya kopyalandı.", Toast.LENGTH_LONG).show()
            try { launch(context, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$YANDEX_NAVIGATOR"))) }
            catch (_: Exception) { launch(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$YANDEX_NAVIGATOR"))) }
        } catch (_: Exception) {
            Toast.makeText(activity, "Yandex Navigasyon açılamadı. Adres panoya kopyalandı.", Toast.LENGTH_LONG).show()
        }
    }
}
