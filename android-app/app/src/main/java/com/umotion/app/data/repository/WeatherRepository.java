package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.Weather;

/**
 * Owner: Member 4. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class WeatherRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    // TODO (Member 4): call a free weather API for the UM campus, e.g. Open-Meteo (no API key):
    //  https://api.open-meteo.com/v1/forecast?latitude=<lat>&longitude=<lng>
    //      &current=temperature_2m,apparent_temperature,precipitation
    //      &hourly=precipitation_probability&timezone=Asia/Kuala_Lumpur
    //  Check the campus coordinates and the API terms before use.

    /** "Simulate rain" switch for demos and testing (stored on the device only). */
    public static boolean simulateRain = false;

    /** FR-10: current and next-hour weather. Used by Members 3 (route choice), 4 and 5. */
    public void getWeather(DataCallback<Weather> callback) {
        callback.onError(notImplemented()); // TODO (Member 4)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
