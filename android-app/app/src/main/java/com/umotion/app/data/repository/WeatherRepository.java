package com.umotion.app.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.Weather;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Owner: Member 4. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 *
 * Weather comes from Open-Meteo (https://open-meteo.com), which is free for non-commercial use
 * and needs no API key. Data is CC BY 4.0: show "Weather data by Open-Meteo.com" in the app.
 */
public class WeatherRepository {

    /** Universiti Malaya main campus, Kuala Lumpur. */
    public static final double CAMPUS_LAT = 3.1209;
    public static final double CAMPUS_LNG = 101.6538;

    static final String FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
            + "?latitude=" + CAMPUS_LAT + "&longitude=" + CAMPUS_LNG
            + "&current=temperature_2m,apparent_temperature,precipitation,weather_code"
            + "&hourly=precipitation_probability,apparent_temperature"
            + "&forecast_hours=3&timezone=Asia/Kuala_Lumpur";

    /** Rain now: at least this much rain in the last 15 minutes (mm). */
    static final double RAIN_NOW_MM = 0.1;
    /** Rain next hour: precipitation probability at or above this (%). */
    static final int RAIN_NEXT_HOUR_PROBABILITY = 50;
    /** Hot: "feels like" temperature at or above this (°C). */
    static final double HOT_FEELS_LIKE_C = 38.0;

    private static final int TIMEOUT_MS = 10_000;

    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    /** Created on first use, so the pure helpers below can run in plain JVM unit tests. */
    @Nullable private static Handler main;

    /** "Simulate rain" switch for demos and testing (stored on the device only). */
    public static boolean simulateRain = false;

    private static final String PREFS = "umotion_weather";
    private static final String KEY_SIMULATE_RAIN = "simulate_rain";

    /** Reads the saved "Simulate rain" switch into {@link #simulateRain}. Called by UMotionApp. */
    public static void loadSimulateRain(Context context) {
        simulateRain = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_SIMULATE_RAIN, false);
    }

    /** Turns "Simulate rain" on or off and remembers it on this device. */
    public static void setSimulateRain(Context context, boolean on) {
        simulateRain = on;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_SIMULATE_RAIN, on).apply();
    }

    /**
     * FR-10: current and next-hour weather. Used by Members 3 (route choice), 4 and 5.
     * The callback runs on the main thread, like the Firebase callbacks, so a ViewModel can call
     * {@code setValue} directly. With {@link #simulateRain} on, it returns rain without a network call.
     */
    public void getWeather(DataCallback<Weather> callback) {
        if (simulateRain) {
            callback.onSuccess(simulatedRain());
            return;
        }
        Handler mainThread = mainThread();
        NETWORK.execute(() -> {
            try {
                Weather weather = parseForecast(download(FORECAST_URL));
                mainThread.post(() -> callback.onSuccess(weather));
            } catch (IOException e) {
                mainThread.post(() -> callback.onError(
                        new IOException("Can't get the weather. Check your internet connection.", e)));
            } catch (JSONException | RuntimeException e) {
                mainThread.post(() -> callback.onError(
                        new IllegalStateException("The weather service sent an unexpected reply.", e)));
            }
        });
    }

    private static synchronized Handler mainThread() {
        if (main == null) {
            main = new Handler(Looper.getMainLooper());
        }
        return main;
    }

    private static String download(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        try {
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("Weather service returned HTTP " + code);
            }
            try (InputStream in = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(
                         new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
                return body.toString();
            }
        } finally {
            connection.disconnect();
        }
    }

    /** Turns an Open-Meteo forecast reply into a {@link Weather}. */
    static Weather parseForecast(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONObject current = root.getJSONObject("current");
        JSONObject hourly = root.getJSONObject("hourly");
        JSONArray times = hourly.getJSONArray("time");
        JSONArray probabilities = hourly.getJSONArray("precipitation_probability");
        JSONArray feelsLike = hourly.getJSONArray("apparent_temperature");

        int next = nextHourIndex(current.getString("time"), times);

        Weather weather = new Weather();
        weather.temperatureC = current.getDouble("temperature_2m");
        weather.feelsLikeC = current.getDouble("apparent_temperature");
        weather.rainProbabilityNextHour = probabilities.isNull(next) ? 0 : probabilities.getInt(next);
        double nextFeelsLike = feelsLike.isNull(next) ? weather.feelsLikeC : feelsLike.getDouble(next);

        weather.now = classifyNow(current.optDouble("precipitation", 0),
                current.optInt("weather_code", 0), weather.feelsLikeC);
        weather.nextHour = classifyNextHour(weather.rainProbabilityNextHour, nextFeelsLike);
        return weather;
    }

    /** Index of the hourly entry one hour after {@code currentTime}. Falls back to 1 (or 0). */
    private static int nextHourIndex(String currentTime, JSONArray times) throws JSONException {
        int fallback = Math.min(1, times.length() - 1);
        LocalDateTime now = parseTime(currentTime);
        if (now == null) {
            return fallback;
        }
        LocalDateTime nextHour = now.truncatedTo(ChronoUnit.HOURS).plusHours(1);
        for (int i = 0; i < times.length(); i++) {
            if (nextHour.equals(parseTime(times.getString(i)))) {
                return i;
            }
        }
        return fallback;
    }

    @Nullable
    private static LocalDateTime parseTime(String text) {
        try {
            return LocalDateTime.parse(text);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // ---- Pure helpers (no Android, no network), unit-tested in WeatherRepositoryTest ----

    /** Rain wins over heat: a covered route matters more than shade. */
    static Weather.Condition classifyNow(double precipitationMm, int weatherCode, double feelsLikeC) {
        if (precipitationMm >= RAIN_NOW_MM || isRainCode(weatherCode)) {
            return Weather.Condition.RAIN;
        }
        if (feelsLikeC >= HOT_FEELS_LIKE_C) {
            return Weather.Condition.HOT;
        }
        return Weather.Condition.CLEAR;
    }

    static Weather.Condition classifyNextHour(int rainProbability, double feelsLikeC) {
        if (rainProbability >= RAIN_NEXT_HOUR_PROBABILITY) {
            return Weather.Condition.RAIN;
        }
        if (feelsLikeC >= HOT_FEELS_LIKE_C) {
            return Weather.Condition.HOT;
        }
        return Weather.Condition.CLEAR;
    }

    /** WMO weather codes for drizzle, rain, showers and thunderstorms. */
    static boolean isRainCode(int code) {
        return (code >= 51 && code <= 67) || (code >= 80 && code <= 82) || (code >= 95 && code <= 99);
    }

    static Weather simulatedRain() {
        Weather weather = new Weather();
        weather.now = Weather.Condition.RAIN;
        weather.nextHour = Weather.Condition.RAIN;
        weather.temperatureC = 26;
        weather.feelsLikeC = 29;
        weather.rainProbabilityNextHour = 100;
        return weather;
    }
}
