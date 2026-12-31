package com.kugadrive.app.car;

import android.util.Log;

import com.google.android.apps.auto.sdk.CarActivity;
import com.google.android.apps.auto.sdk.CarActivityService;

public class CarService extends CarActivityService {
    private static final String TAG = "KugaCarService";

    @Override
    public void onCreate() {
        Log.i(TAG, "CarService onCreate");
        super.onCreate();
    }

    @Override
    public void onDestroy() {
        Log.i(TAG, "CarService onDestroy");
        super.onDestroy();
    }

    @Override
    public Class<? extends CarActivity> getCarActivity() {
        Log.i(TAG, "getCarActivity -> MainCarActivity");
        return MainCarActivity.class;
    }
}
