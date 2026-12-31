package com.kugadrive.app.car;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.support.car.Car;
import android.support.car.CarConnectionCallback;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Launches the dedicated Kuga CarActivity through Android Auto's first-party
 * car manager. This follows the same startCarActivity flow used by Fermata/Mola.
 */
public final class KugaProjectionLauncher {
    public enum Result { STARTED, REJECTED, FAILED }

    private static final String CATEGORY_PROJECTION =
            "com.google.android.gms.car.category.CATEGORY_PROJECTION";
    private static final String CATEGORY_PROJECTION_OEM =
            "com.google.android.gms.car.category.CATEGORY_PROJECTION_OEM";
    private static final long CONNECT_TIMEOUT_MS = 10000L;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Car inFlight;
    private static final List<Consumer<Result>> CALLBACKS = new ArrayList<>();

    private KugaProjectionLauncher() { }

    public static void open(Context context, Consumer<Result> callback) {
        Context app = context.getApplicationContext();
        MAIN.post(() -> {
            CALLBACKS.add(callback);
            if (inFlight != null) return;
            try {
                Car car = Car.createCar(app, new CarConnectionCallback() {
                    @Override public void onConnected(Car connectedCar) {
                        if (inFlight != connectedCar) {
                            disconnect(connectedCar);
                            return;
                        }
                        finish(connectedCar, start(app, connectedCar));
                    }

                    @Override public void onDisconnected(Car disconnectedCar) {
                        if (inFlight == disconnectedCar) finish(disconnectedCar, Result.FAILED);
                    }
                });
                if (car == null) {
                    notifyFinished(Result.FAILED);
                    return;
                }
                inFlight = car;
                MAIN.postDelayed(() -> {
                    if (inFlight == car) finish(car, Result.FAILED);
                }, CONNECT_TIMEOUT_MS);
                car.connect();
            } catch (Throwable error) {
                Car car = inFlight;
                inFlight = null;
                if (car != null) disconnect(car);
                notifyFinished(Result.FAILED);
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Result start(Context context, Car car) {
        try {
            Object manager = car.getCarManager("car_1p");
            Class<?> managerApi = Class.forName("p000.r50");
            if (!managerApi.isInstance(manager)) {
                manager = car.getCarManager((Class) managerApi);
            }
            if (!managerApi.isInstance(manager)) return Result.FAILED;

            Method start = managerApi.getMethod("startCarActivity", Intent.class);
            for (int variant = 0; variant < 3; variant++) {
                try {
                    start.invoke(manager, projectionIntent(context, variant));
                    return Result.STARTED;
                } catch (InvocationTargetException wrapped) {
                    Throwable cause = wrapped.getCause();
                    if (cause instanceof IllegalArgumentException) continue;
                    return Result.FAILED;
                } catch (IllegalArgumentException rejected) {
                    continue;
                }
            }
            return Result.REJECTED;
        } catch (Throwable error) {
            return Result.FAILED;
        }
    }

    private static Intent projectionIntent(Context context, int variant) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.setComponent(new ComponentName(context, CarService.class));
        if (variant < 2) intent.addCategory(CATEGORY_PROJECTION);
        if (variant == 0) {
            intent.addCategory(CATEGORY_PROJECTION_OEM);
            intent.putExtra("android.intent.extra.PACKAGE_NAME", context.getPackageName());
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        return intent;
    }

    private static void finish(Car car, Result result) {
        if (inFlight != car) return;
        inFlight = null;
        disconnect(car);
        notifyFinished(result);
    }

    private static void disconnect(Car car) {
        try { car.disconnect(); } catch (Throwable ignored) { }
    }

    private static void notifyFinished(Result result) {
        List<Consumer<Result>> callbacks = new ArrayList<>(CALLBACKS);
        CALLBACKS.clear();
        for (Consumer<Result> callback : callbacks) {
            try { callback.accept(result); } catch (Throwable ignored) { }
        }
    }
}
