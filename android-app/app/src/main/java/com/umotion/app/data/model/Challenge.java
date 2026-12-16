package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: challenges/{challengeId}. Owner: Member 6. */
public class Challenge {

    @DocumentId public String id;
    public String creatorUid;
    public String title;
    public String metric;          // STEPS / ACTIVE_MIN
    public long targetValue;
    public String scope;           // OPEN / FACULTY / COLLEGE
    public String scopeValue;      // faculty or college name when scope != OPEN
    public Timestamp startDate;
    public Timestamp endDate;

    public Challenge() { }
}
