package com.kugadrive.app.car

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.os.Parcel
import android.view.MotionEvent
import android.view.Surface
import rikka.shizuku.Shizuku

object KugaShizukuMirror {
    private const val DESCRIPTOR = "com.kugadrive.app.car.KugaPhoneDisplayService"
    @Volatile private var service: IBinder? = null
    @Volatile private var connecting = false
    private var callback: (() -> Unit)? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = binder
            connecting = false
            callback?.invoke()
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            connecting = false
        }
    }

    fun isRunning(): Boolean = try { Shizuku.pingBinder() && !Shizuku.isPreV11() } catch (_: Throwable) { false }
    fun hasPermission(): Boolean = try { isRunning() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED } catch (_: Throwable) { false }

    fun bind(context: Context, onConnected: () -> Unit) {
        if (service?.pingBinder() == true) { onConnected(); return }
        callback = onConnected
        if (connecting) return
        connecting = true
        try {
            val args = Shizuku.UserServiceArgs(
                ComponentName(context.packageName, KugaPhoneDisplayService::class.java.name)
            ).daemon(false).processNameSuffix("kuga_phone_display").debuggable(BuildConfig.DEBUG).version(1)
            Shizuku.bindUserService(args, connection)
        } catch (error: Throwable) {
            connecting = false
            throw error
        }
    }

    private fun transact(code: Int, write: (Parcel) -> Unit = {}, read: (Parcel) -> Unit = {}) {
        val binder = service ?: throw IllegalStateException("Shizuku ekran servisine bağlanılamadı.")
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(DESCRIPTOR)
            write(data)
            binder.transact(code, data, reply, 0)
            reply.readException()
            read(reply)
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    fun createDisplay(surface: Surface, width: Int, height: Int, density: Int): Int {
        var id = -1
        transact(1, {
            surface.writeToParcel(it, 0)
            it.writeInt(width); it.writeInt(height); it.writeInt(density)
        }, { id = it.readInt() })
        return id
    }

    fun sendTouch(event: MotionEvent) {
        val action = event.actionMasked
        transact(2, {
            it.writeInt(action); it.writeFloat(event.x); it.writeFloat(event.y); it.writeLong(event.eventTime)
        })
    }

    fun launch(component: String): String {
        var result = ""
        transact(3, { it.writeString(component) }, { result = it.readString() ?: "" })
        return result
    }

    fun key(keyCode: Int) { transact(4, { it.writeInt(keyCode) }) }
    fun release() {
        try { transact(5) } catch (_: Throwable) { }
    }
}
