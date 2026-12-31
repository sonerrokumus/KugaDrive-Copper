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
 * Opens KugaDrive's custom CarActivity from the Android Auto media entry.
 *
 * Android Auto first connects to the media browser service. The media service
 * exposes a playable "Open Kuga Copper" item; selecting it calls this launcher,
 * which asks Android Auto's first-party car manager to start our projection
 * CarService on the head unit.
 */
// KugaDrive Android Auto launch bridge; build trigger commit.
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

    private static Result start(Context context, Car car) {
        try {
            Object manager = car.getCarManager("car_1p");
            if (manager == null) return Result.FAILED;
            Class<?> managerApi = Class.forName("com.google.android.gms.car.CarFirstPartyManager");
            Method start = managerApi.getMethod("startCarActivity", Intent.class);

            for (int variant = 0; variant < 3; variant++) {
                Intent intent = projectionIntent(context, variant);
                try {
                    start.invoke(manager, intent);
                    return Result.STARTED;
                } catch (InvocationTargetException wrapped) {
                    Throwable cause = wrapped.getCause();
                    if (cause instanceof IllegalArgumentException) continue;
                    return Result.FAILED;
                } catch (IllegalArgumentException rejected) {
                    continue;
                } catch (Throwable error) {
                    return Result.FAILED;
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
