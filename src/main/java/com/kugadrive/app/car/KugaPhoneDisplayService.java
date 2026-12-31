package com.kugadrive.app.car;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.AttributionSource;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.os.Binder;
import android.os.Build;
import android.os.Parcel;
import android.os.Process;
import android.os.SystemClock;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import java.lang.reflect.Method;

/**
 * Runs as the Shizuku user-service (shell UID). It creates a touch-enabled
 * virtual display whose Surface is owned by the car projection activity.
 */
public final class KugaPhoneDisplayService extends Binder {
    private static final String DESCRIPTOR = "com.kugadrive.app.car.KugaPhoneDisplayService";
    private VirtualDisplay display;
    private long downTime;
    private Object inputManager;
    private Method injectMethod;
    private Method setDisplayIdMethod;

    public KugaPhoneDisplayService() { }

    private Context shellContext() throws Exception {
        Class<?> activityThread = Class.forName("android.app.ActivityThread");
        Object thread = activityThread.getMethod("systemMain").invoke(null);
        Context system = (Context) activityThread.getMethod("getSystemContext").invoke(thread);
        return new ContextWrapper(system) {
            @Override public String getPackageName() { return "com.android.shell"; }
            @Override public String getOpPackageName() { return "com.android.shell"; }
            @Override public Context getApplicationContext() { return this; }
            @Override public AttributionSource getAttributionSource() {
                if (Build.VERSION.SDK_INT >= 31) {
                    return new AttributionSource.Builder(Process.myUid())
                            .setPackageName("com.android.shell").build();
                }
                return super.getAttributionSource();
            }
        };
    }

    private int createDisplay(Surface surface, int width, int height, int density) throws Exception {
        releaseDisplay();
        if (surface == null || !surface.isValid() || width <= 0 || height <= 0) return -1;
        DisplayManager manager = (DisplayManager) DisplayManager.class
                .getDeclaredConstructor(Context.class).newInstance(shellContext());
        int flags = 1867; // public + presentation + own-content + touch + trusted/system display flags
        if (Build.VERSION.SDK_INT >= 31) flags |= 2048;
        if (Build.VERSION.SDK_INT >= 33) flags |= (Build.VERSION.SDK_INT >= 34 ? 61440 : 12288);
        Method create = DisplayManager.class.getDeclaredMethod("createVirtualDisplay",
                String.class, int.class, int.class, int.class, Surface.class, int.class);
        create.setAccessible(true);
        display = (VirtualDisplay) create.invoke(manager, "KugaDrive / Telefon",
                width, height, density, surface, flags);
        return display == null ? -1 : display.getDisplay().getDisplayId();
    }

    private void initInput() throws Exception {
        if (injectMethod != null) return;
        Class<?> cls;
        try {
            cls = Class.forName("android.hardware.input.InputManagerGlobal");
            inputManager = cls.getMethod("getInstance").invoke(null);
        } catch (Throwable ignored) {
            cls = Class.forName("android.hardware.input.InputManager");
            inputManager = cls.getMethod("getInstance").invoke(null);
        }
        injectMethod = cls.getMethod("injectInputEvent", InputEvent.class, int.class);
        try { setDisplayIdMethod = InputEvent.class.getMethod("setDisplayId", int.class); }
        catch (Throwable ignored) { setDisplayIdMethod = null; }
    }

    private void inject(InputEvent event) throws Exception {
        if (display == null) return;
        initInput();
        if (setDisplayIdMethod == null) throw new IllegalStateException("Bu Android sürümünde ekran hedefleme desteklenmiyor.");
        setDisplayIdMethod.invoke(event, display.getDisplay().getDisplayId());
        Object result = injectMethod.invoke(inputManager, event, 0);
        if (Boolean.FALSE.equals(result)) throw new IllegalStateException("Dokunma olayı Android tarafından kabul edilmedi.");
    }

    private void touch(int action, float x, float y, long eventTime) throws Exception {
        long now = SystemClock.uptimeMillis();
        if (action == MotionEvent.ACTION_DOWN) downTime = now;
        if (downTime == 0) downTime = now;
        MotionEvent event = MotionEvent.obtain(downTime, now, action, x, y, 0);
        try { inject(event); } finally { event.recycle(); }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) downTime = 0;
    }

    private void key(int keyCode) throws Exception {
        long now = SystemClock.uptimeMillis();
        inject(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0));
        inject(new KeyEvent(now, now + 1, KeyEvent.ACTION_UP, keyCode, 0));
    }

    private String launch(String component) throws Exception {
        if (display == null) return "Önce sanal ekranı başlat.";
        java.lang.Process process;
        if ("__HOME__".equals(component)) {
            process = new ProcessBuilder("am", "start", "--display",
                    String.valueOf(display.getDisplay().getDisplayId()),
                    "-a", "android.intent.action.MAIN", "-c", "android.intent.category.HOME")
                    .redirectErrorStream(true).start();
        } else {
            process = new ProcessBuilder("am", "start", "--display",
                    String.valueOf(display.getDisplay().getDisplayId()),
                    "-n", component, "-f", "270532640").redirectErrorStream(true).start();
        }
        java.io.ByteArrayOutputStream outputBytes = new java.io.ByteArrayOutputStream();
        try (java.io.InputStream input = process.getInputStream()) {
            byte[] buffer = new byte[2048];
            int count;
            while ((count = input.read(buffer)) != -1) outputBytes.write(buffer, 0, count);
        }
        process.waitFor();
        String output = outputBytes.toString("UTF-8").trim();
        return output.contains("Error") ? output : "";
    }

    private void releaseDisplay() {
        VirtualDisplay old = display;
        display = null;
        if (old != null) {
            try { old.setSurface(null); } catch (Throwable ignored) { }
            try { old.release(); } catch (Throwable ignored) { }
        }
        downTime = 0;
    }

    @Override public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws android.os.RemoteException {
        if (code == INTERFACE_TRANSACTION) {
            if (reply != null) reply.writeString(DESCRIPTOR);
            return true;
        }
        if (code < 1 || code > 5) return super.onTransact(code, data, reply, flags);
        data.enforceInterface(DESCRIPTOR);
        try {
            switch (code) {
                case 1: {
                    Surface surface = Surface.CREATOR.createFromParcel(data);
                    int id = createDisplay(surface, data.readInt(), data.readInt(), data.readInt());
                    if (reply != null) { reply.writeNoException(); reply.writeInt(id); }
                    break;
                }
                case 2:
                    touch(data.readInt(), data.readFloat(), data.readFloat(), data.readLong());
                    if (reply != null) reply.writeNoException();
                    break;
                case 3: {
                    String result = launch(data.readString());
                    if (reply != null) { reply.writeNoException(); reply.writeString(result); }
                    break;
                }
                case 4:
                    key(data.readInt());
                    if (reply != null) reply.writeNoException();
                    break;
                case 5:
                    releaseDisplay();
                    if (reply != null) reply.writeNoException();
                    break;
            }
        } catch (Throwable error) {
            if (reply != null) reply.writeException(new IllegalStateException(error.getMessage(), error));
        }
        return true;
    }
}
