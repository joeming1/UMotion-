package com.umotion.app.ui.alerts;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/**
 * FR-11 background check (WorkManager, minimum period 15 min). Owner: Member 4.
 * TODO (Member 4): if the next class starts within alertSettings.minutesBeforeClass and rain/heat
 *  is expected, post a notification with the leave time and the covered route.
 *  Remember: POST_NOTIFICATIONS runtime permission on Android 13+.
 */
public class WeatherAlertWorker extends Worker {

    public WeatherAlertWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        return Result.success();
    }
}
