package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.HazardReport;

import java.util.List;

/**
 * Owner: Member 6. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class ReportRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** How long a report stays active unless confirmed again. */
    public static final long REPORT_LIFETIME_HOURS = 3;

    /** FR-16: create a report (reporterUid = current user, expiresAt = now + 3 h). */
    public void report(HazardReport report, DataCallback<String> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    /** FR-17: reports that have not expired. Used by RoutePlanner (Member 3) to avoid routes. */
    public void getActiveReports(DataCallback<List<HazardReport>> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    /** FR-17: status = STILL_THERE / CLEARED (one confirmation per user). */
    public void confirm(String reportId, String status, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
