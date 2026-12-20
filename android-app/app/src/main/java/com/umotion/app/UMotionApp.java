package com.umotion.app;

import android.app.Application;

import com.google.firebase.FirebaseApp;
import com.umotion.app.data.repository.WeatherRepository;

/**
 * Application entry point. Initialises Firebase once for the whole app.
 */
public class UMotionApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);
        WeatherRepository.loadSimulateRain(this);

        // TODO (Member 1): enable App Check once the Firebase project is set up.
        //  Debug builds:   DebugAppCheckProviderFactory.getInstance()
        //  Release builds: PlayIntegrityAppCheckProviderFactory.getInstance()
        //  FirebaseAppCheck.getInstance().installAppCheckProviderFactory(...);
        //  See https://firebase.google.com/docs/app-check/android/play-integrity-provider
    }
}
