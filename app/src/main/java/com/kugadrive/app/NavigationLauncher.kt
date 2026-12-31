package com.kugadrive.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object NavigationLauncher {
    private const val GOOGLE_MAPS = "com.google.android.apps.maps"
    private const val YANDEX_MAPS = "ru.yandex.yandexmaps"
    private const val YANDEX_NAVIGATOR = "ru.yandex.yandexnavi"

    private fun launchInstalled(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    private fun launchWeb(context: Context, url: String, errorMessage: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
        }
    }

    @JvmStatic
    fun openGoogle(context: Context) {
        try {
            if (!launchInstalled(context, GOOGLE_MAPS)) {
                launchWeb(context, "https://www.google.com/maps", "Google Haritalar açılamadı.")
            }
        } catch (_: Exception) {
            launchWeb(context, "https://www.google.com/maps", "Google Haritalar açılamadı.")
        }
    }

    @JvmStatic
    fun openYandexMaps(context: Context) {
        try {
            if (!launchInstalled(context, YANDEX_MAPS)) {
                launchWeb(context, "https://yandex.com/maps/", "Yandex Haritalar açılamadı.")
            }
        } catch (_: Exception) {
            launchWeb(context, "https://yandex.com/maps/", "Yandex Haritalar açılamadı.")
        }
    }

    @JvmStatic
    fun openYandexNavigator(context: Context) {
        try {
            if (!launchInstalled(context, YANDEX_NAVIGATOR)) {
                Toast.makeText(context, "Yandex Navigasyon yüklü değil.", Toast.LENGTH_LONG).show()
                launchWeb(context, "https://play.google.com/store/apps/details?id=$YANDEX_NAVIGATOR",
                    "Yandex Navigasyon açılamadı.")
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Yandex Navigasyon açılamadı.", Toast.LENGTH_LONG).show()
        }
    }
}
