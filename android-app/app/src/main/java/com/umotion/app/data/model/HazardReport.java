package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: reports/{reportId}. A user report about a route problem. Owner: Member 6. */
public class HazardReport {

    @DocumentId public String id;
    public String routeId;
    public String type;            // FLOOD / FALLEN_TREE / BLOCKED / SLIPPERY
    public String note;            // optional
    public String reporterUid;
    public Timestamp createdAt;
    public Timestamp expiresAt;    // createdAt + 3 hours; expired reports are ignored

    public HazardReport() { }
}
