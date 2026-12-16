package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}/recommendations/{id}. Owner: Member 5. */
public class Recommendation {

    @DocumentId public String id;
    public String catalogueId;
    public Timestamp slotStart;
    public long durationMin;
    public String reason;
    public String source;              // AI / RULE
    public String status = "SHOWN";    // SHOWN / DONE / SKIPPED
    public String feedback;            // UP / DOWN / null
    public Timestamp createdAt;

    public Recommendation() { }
}
