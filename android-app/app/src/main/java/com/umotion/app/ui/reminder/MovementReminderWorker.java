package com.umotion.app.ui.reminder;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/**
 * FR-10 background check (WorkManager, minimum period 15 min). Owner: Member 4.
 * TODO (Member 4): check the timetable block / step delta and post a notification.
 *  Remember: POST_NOTIFICATIONS runtime permission on Android 13+.
 */
public class MovementReminderWorker extends Worker {

    public MovementReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        return Result.success();
    }
}
