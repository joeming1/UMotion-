package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.ActivityLog;
import com.umotion.app.data.model.CatalogueItem;

import java.util.List;

/**
 * Owner: Member 3. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class ActivityRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-08: save a manual / planned activity. */
    public void log(ActivityLog log, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 3)
    }

    /** FR-07: save today's step total from the step counter. */
    public void saveDailySteps(String date, long steps, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 3)
    }

    /** FR-09: range = DAY / WEEK / MONTH. */
    public void getHistory(String range, DataCallback<List<ActivityLog>> callback) {
        callback.onError(notImplemented()); // TODO (Member 3)
    }

    /** FR-09: total steps and active minutes for the last 7 days. Used by Members 4, 5 and 6. */
    public void getWeeklySummary(DataCallback<WeeklySummary> callback) {
        callback.onError(notImplemented()); // TODO (Member 3)
    }

    /** UM activity catalogue (read-only, seeded). Used by Members 2 and 5. */
    public void getCatalogue(DataCallback<List<CatalogueItem>> callback) {
        callback.onError(notImplemented()); // TODO (Member 3)
    }

    public static class WeeklySummary {
        public long totalSteps;
        public long activeMinutes;
        public int sessions;
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
