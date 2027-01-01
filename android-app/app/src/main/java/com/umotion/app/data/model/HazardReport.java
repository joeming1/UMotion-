package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

/** Document: reports/{reportId}. A user report about a route problem. Owner: Member 6. */
public class HazardReport {

    @DocumentId public String id;
    public String routeId;
    public String type;            // FLOOD / FALLEN_TREE / BLOCKED / SLIPPERY
    public String note;            // optional
    public String reporterUid;
    public Timestamp createdAt;
    public Timestamp expiresAt;    // createdAt + 3 hours; expired reports are ignored

    /** The newest answer from the confirmations below this report, or null. Not saved in it. */
    @Exclude public ReportConfirmation latestConfirmation;

    public HazardReport() { }

    /** True if the last person to check said the problem is gone. Static, so Firestore doesn't save it. */
    public static boolean isCleared(HazardReport report) {
        return report.latestConfirmation != null
                && "CLEARED".equals(report.latestConfirmation.status);
    }
}
