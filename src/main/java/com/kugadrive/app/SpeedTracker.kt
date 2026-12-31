package com.kugadrive.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import java.util.concurrent.CopyOnWriteArraySet

/** GPS ile hız ve yolculuk bilgisi. Uygulama genelinde tek bir örnek vardır. */
object SpeedTracker : LocationListenerCompat {

    @Volatile var speedKmh = 0f
        private set
    @Volatile var maxKmh = 0f
        private set
    @Volatile var distanceM = 0f
        private set

    private var startMs = 0L
    private var last: Location? = null
    private var running = false
    private val listeners = CopyOnWriteArraySet<() -> Unit>()

    fun hasPermission(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun addListener(l: () -> Unit) { listeners.add(l) }
    fun removeListener(l: () -> Unit) { listeners.remove(l) }

    @SuppressLint("MissingPermission")
    fun start(ctx: Context) {
        if (running || !hasPermission(ctx)) return
        val lm = ctx.applicationContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) return
        lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
        running = true
        if (startMs == 0L) startMs = SystemClock.elapsedRealtime()
    }

    fun stop(ctx: Context) {
        if (!running) return
        val lm = ctx.applicationContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        lm.removeUpdates(this)
        running = false
    }

    fun reset() {
        maxKmh = 0f; distanceM = 0f; last = null
        startMs = SystemClock.elapsedRealtime()
        listeners.forEach { it() }
    }

    fun averageKmh(): Float {
        val hours = (SystemClock.elapsedRealtime() - startMs) / 3_600_000f
        return if (hours > 0.0005f) (distanceM / 1000f) / hours else 0f
    }

    override fun onLocationChanged(location: Location) {
        var v = if (location.hasSpeed()) location.speed * 3.6f else 0f
        if (v < 2f) v = 0f // GPS gürültüsü: duruyorken titremesin
        speedKmh = v
        if (v > maxKmh) maxKmh = v
        last?.let { if (v > 0f) distanceM += it.distanceTo(location) }
        last = location
        listeners.forEach { it() }
    }
}
