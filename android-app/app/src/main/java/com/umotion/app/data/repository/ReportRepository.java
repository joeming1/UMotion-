package com.umotion.app.data.repository;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.ReportConfirmation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class ReportRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** How long a report stays active unless confirmed again. */
    public static final long REPORT_LIFETIME_HOURS = 3;

    private static final Set<String> VALID_TYPES = new HashSet<>(Arrays.asList(
            "FLOOD", "FALLEN_TREE", "BLOCKED", "SLIPPERY"
    ));

    private static final Set<String> VALID_STATUSES = new HashSet<>(Arrays.asList(
            "STILL_THERE", "CLEARED"
    ));

    /** FR-16: create a report (reporterUid = current user, expiresAt = now + 3 h). */
    public void report(HazardReport report, DataCallback<String> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }
        if (report == null || report.routeId == null || report.routeId.trim().isEmpty()) {
            callback.onError(new IllegalArgumentException("Route ID is required."));
            return;
        }
        if (report.type == null || !VALID_TYPES.contains(report.type)) {
            callback.onError(new IllegalArgumentException("Invalid report type."));
            return;
        }

        long nowMs = System.currentTimeMillis();
        long expiresMs = nowMs + TimeUnit.HOURS.toMillis(REPORT_LIFETIME_HOURS);

        report.reporterUid = uid;
        report.createdAt = new Timestamp(new Date(nowMs));
        report.expiresAt = new Timestamp(new Date(expiresMs));

        DocumentReference ref = db.collection(FirestorePaths.REPORTS).document();
        ref.set(report)
                .addOnSuccessListener(unused -> callback.onSuccess(ref.getId()))
                .addOnFailureListener(callback::onError);
    }

    /**
     * FR-17: reports that have not expired or been cleared. Used by RoutePlanner (Member 3) to
     * avoid routes.
     */
    public void getActiveReports(DataCallback<List<HazardReport>> callback) {
        getReports(new DataCallback<List<HazardReport>>() {
            @Override
            public void onSuccess(List<HazardReport> reports) {
                callback.onSuccess(withoutCleared(reports));
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }

    /** FR-17: reports that have not expired, with the newest answer to each, cleared ones too. */
    public void getReports(DataCallback<List<HazardReport>> callback) {
        Timestamp now = Timestamp.now();
        db.collection(FirestorePaths.REPORTS)
                .whereGreaterThan("expiresAt", now)
                .orderBy("expiresAt", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snapshot ->
                        addLatestConfirmations(snapshot.toObjects(HazardReport.class), callback))
                .addOnFailureListener(callback::onError);
    }

    /** If an answer can't be read, its report still counts: better to avoid a route than walk into a flood. */
    private void addLatestConfirmations(List<HazardReport> reports,
                                        DataCallback<List<HazardReport>> callback) {
        List<Task<QuerySnapshot>> reads = new ArrayList<>();
        for (HazardReport report : reports) {
            reads.add(db.collection(FirestorePaths.REPORTS)
                    .document(report.id)
                    .collection(FirestorePaths.CONFIRMATIONS)
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .limit(1)
                    .get());
        }
        Tasks.whenAllComplete(reads).addOnSuccessListener(done -> {
            for (int i = 0; i < reports.size(); i++) {
                Task<QuerySnapshot> read = reads.get(i);
                if (read.isSuccessful() && !read.getResult().isEmpty()) {
                    reports.get(i).latestConfirmation = read.getResult().getDocuments().get(0)
                            .toObject(ReportConfirmation.class);
                }
            }
            callback.onSuccess(reports);
        });
    }

    static List<HazardReport> withoutCleared(List<HazardReport> reports) {
        List<HazardReport> active = new ArrayList<>();
        for (HazardReport report : reports) {
            if (!HazardReport.isCleared(report)) {
                active.add(report);
            }
        }
        return active;
    }

    /** FR-17: status = STILL_THERE / CLEARED (one confirmation per user). */
    public void confirm(String reportId, String status, DataCallback<Void> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }
        if (reportId == null || reportId.trim().isEmpty()) {
            callback.onError(new IllegalArgumentException("Report ID is required."));
            return;
        }
        if (status == null || !VALID_STATUSES.contains(status)) {
            callback.onError(new IllegalArgumentException("Status must be STILL_THERE or CLEARED."));
            return;
        }

        ReportConfirmation confirmation = new ReportConfirmation();
        confirmation.uid = uid;
        confirmation.status = status;
        confirmation.updatedAt = Timestamp.now();

        db.collection(FirestorePaths.REPORTS)
                .document(reportId)
                .collection(FirestorePaths.CONFIRMATIONS)
                .document(uid)
                .set(confirmation)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(callback::onError);
    }

    private String getCurrentUid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : null;
    }
}