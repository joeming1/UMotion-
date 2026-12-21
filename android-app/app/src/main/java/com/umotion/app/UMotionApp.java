package com.umotion.app;

import android.app.Application;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.AppCheckProviderFactory;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;

/**
 * Application entry point. Initialises Firebase once for the whole app.
 */
public class UMotionApp extends Application {

    private static final String TAG = "UMotionApp";
    private static final String DEBUG_APP_CHECK_FACTORY = "com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory";

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);

        FirebaseAppCheck appCheck = FirebaseAppCheck.getInstance();
        appCheck.installAppCheckProviderFactory(createAppCheckFactory());
    }

    private AppCheckProviderFactory createAppCheckFactory() {
        if (BuildConfig.DEBUG) {
            try {
                Class<?> debugClass = Class.forName(DEBUG_APP_CHECK_FACTORY);
                return (AppCheckProviderFactory) debugClass
                        .getMethod("getInstance")
                        .invoke(null);
            } catch (Exception e) {
                Log.w(TAG, "Debug App Check factory unavailable, falling back to Play Integrity", e);
            }
        }
        return PlayIntegrityAppCheckProviderFactory.getInstance();
    }
}
