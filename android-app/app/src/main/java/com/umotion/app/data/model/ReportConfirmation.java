package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: reports/{reportId}/confirmations/{uid}. One per user. Owner: Member 6. */
public class ReportConfirmation {

    @DocumentId public String uid;
    public String status;          // STILL_THERE / CLEARED
    public Timestamp updatedAt;

    public ReportConfirmation() { }
}
