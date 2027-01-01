package com.umotion.app.ui.alerts;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.umotion.app.R;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;
import com.umotion.app.data.repository.AlertRepository;
import com.umotion.app.data.repository.AuthRepository;
import com.umotion.app.data.repository.TimetableRepository;
import com.umotion.app.data.repository.WeatherRepository;
import com.umotion.app.ui.MainActivity;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * FR-11 background check (WorkManager, every 15 min). Owner: Member 4.
 * If the next class starts soon, rain or heat is expected, and it is not quiet hours,
 * posts one notification for that class.
 * TODO (Member 4): add the leave time and covered route once Member 3's RouteRepository is ready.
 */
public class WeatherAlertWorker extends Worker {

    public static final String CHANNEL_ID = "weather_alerts";
    private static final String PERIODIC_WORK = "weatherAlertCheck";
    private static final String ONE_TIME_WORK = "weatherAlertCheckNow";
    private static final int NOTIFICATION_ID = 1101;

    /** WorkManager runs at most every 15 minutes, so the window is never shorter than that. */
    static final int MIN_WINDOW_MINUTES = 15;
    private static final long WAIT_SECONDS = 30;

    private static final String PREFS = "umotion_alerts";
    private static final String KEY_LAST_ALERT = "last_alert";
    private static final String KEY_ASKED_PERMISSION = "asked_permission";

    public WeatherAlertWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    /** Starts the 15-minute background check. Safe to call on every app start. */
    public static void schedule(Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                WeatherAlertWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    /** Android 13+ needs the user's permission to post alerts; older versions don't. */
    public static boolean canNotify(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * True the first time it is called on a phone where alerts still need permission: Home then asks
     * for it, as alerts are on by default. Only once; Alert settings can ask again.
     */
    public static boolean shouldAskOnHome(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (canNotify(context) || prefs.getBoolean(KEY_ASKED_PERMISSION, false)) {
            return false;
        }
        prefs.edit().putBoolean(KEY_ASKED_PERMISSION, true).apply();
        return true;
    }

    /** Runs the check once now (for "Check now" on the Alert settings screen). */
    public static void checkNow(Context context) {
        WorkManager.getInstance(context).enqueueUniqueWork(ONE_TIME_WORK, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequest.from(WeatherAlertWorker.class));
    }

    @NonNull
    @Override
    public Result doWork() {
        if (!new AuthRepository().isSignedIn()) {
            return Result.success();
        }
        try {
            UserProfile.AlertSettings settings = await(new AlertRepository()::getSettings);
            TimetableSlot next = await(new TimetableRepository()::getNextClass);
            LocalDateTime now = LocalDateTime.now(TimetableRepository.CAMPUS_ZONE);
            if (!isClassSoon(settings, next, now)) {
                return Result.success();   // nothing to check: no need to call the weather API
            }
            Weather weather = await(new WeatherRepository()::getWeather);
            if (!shouldAlert(settings, next, weather, now)) {
                return Result.success();
            }
            String key = alertKey(next, now.toLocalDate());
            SharedPreferences prefs = getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (key.equals(prefs.getString(KEY_LAST_ALERT, null))) {
                return Result.success();   // already alerted for this class today
            }
            if (postNotification(next, weather)) {
                prefs.edit().putString(KEY_LAST_ALERT, key).apply();
            }
            return Result.success();
        } catch (Exception e) {
            return Result.retry();
        }
    }

    // ---- Pure decision logic, unit-tested in WeatherAlertWorkerTest ----

    /** True if alerts are on, it is not quiet hours and {@code next} starts within the window. */
    static boolean isClassSoon(@Nullable UserProfile.AlertSettings settings,
                               @Nullable TimetableSlot next, LocalDateTime now) {
        if (settings == null || !settings.enabled || next == null
                || TimetableSlot.isOnline(next)) {   // online: no walk to warn about
            return false;
        }
        if (AlertRepository.isQuietTime(settings, now.toLocalTime())) {
            return false;
        }
        Long minutes = minutesUntil(next.startTime, now.toLocalTime());
        long window = Math.max(settings.minutesBeforeClass, MIN_WINDOW_MINUTES);
        return minutes != null && minutes >= 0 && minutes <= window;
    }

    /** {@link #isClassSoon} and the weather is bad for walking (rain or heat). */
    static boolean shouldAlert(@Nullable UserProfile.AlertSettings settings,
                               @Nullable TimetableSlot next, @Nullable Weather weather,
                               LocalDateTime now) {
        return isClassSoon(settings, next, now) && weather != null && weather.isBadForWalking();
    }

    @Nullable
    static Long minutesUntil(@Nullable String startTime, LocalTime now) {
        String normalized = AlertRepository.normalizeTime(startTime);
        if (normalized == null) {
            return null;
        }
        try {
            return Duration.between(now.withSecond(0).withNano(0), LocalTime.parse(normalized))
                    .toMinutes();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** One alert per class per day. */
    static String alertKey(TimetableSlot slot, LocalDate date) {
        return date + "|" + slot.id + "|" + slot.startTime;
    }

    // ---- Notification ----

    private boolean postNotification(TimetableSlot next, Weather weather) {
        Context context = getApplicationContext();
        if (!canNotify(context)) {
            return false;
        }
        createChannel(context);

        boolean rain = weather.now == Weather.Condition.RAIN
                || weather.nextHour == Weather.Condition.RAIN;
        @StringRes int title = rain ? R.string.alert_notification_title_rain
                : R.string.alert_notification_title_hot;
        @StringRes int tip = rain ? R.string.alert_notification_tip_rain
                : R.string.alert_notification_tip_hot;
        String text = context.getString(R.string.alert_notification_text,
                next.courseCode, AlertRepository.normalizeTime(next.startTime), context.getString(tip));

        Intent open = new Intent(context, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_routes)
                .setContentTitle(context.getString(title))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pending)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build());
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    private static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.alert_channel_name), NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.alert_channel_desc));
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    // ---- Waiting for the async repositories (this runs on a background thread) ----

    private interface AsyncCall<T> {
        void run(DataCallback<T> callback);
    }

    @Nullable
    private static <T> T await(AsyncCall<T> call) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Exception> error = new AtomicReference<>();
        call.run(new DataCallback<T>() {
            @Override
            public void onSuccess(T data) {
                result.set(data);
                done.countDown();
            }

            @Override
            public void onError(Exception e) {
                error.set(e);
                done.countDown();
            }
        });
        if (!done.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out");
        }
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
