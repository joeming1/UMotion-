package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}/plannedActivities/{id}. Owner: Member 2. */
public class PlannedActivity {

    @DocumentId public String id;
    public String catalogueId;
    public Timestamp scheduledStart;
    public long durationMin;
    public String status = "PLANNED";   // PLANNED / DONE / SKIPPED
    public String recommendationId;     // set if planned from a recommendation

    public PlannedActivity() { }
}
