package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}/dailySteps/{yyyy-MM-dd}. Owner: Member 3. */
public class DailySteps {

    @DocumentId public String date;   // yyyy-MM-dd
    public long steps;
    public Timestamp updatedAt;

    public DailySteps() { }
}
