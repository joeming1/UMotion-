package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}/activityLogs/{logId}. Owner: Member 3. */
public class ActivityLog {

    @DocumentId public String id;
    public String catalogueId;     // null for a custom activity
    public String customType;
    public long durationMin;
    public Double distanceKm;      // optional
    public Long steps;             // optional
    public String source;          // MANUAL / SENSOR / PLANNED
    public Timestamp loggedAt;

    public ActivityLog() { }
}
