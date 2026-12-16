package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: challenges/{challengeId}/participants/{uid}. Owner: Member 6. */
public class ChallengeParticipant {

    @DocumentId public String uid;
    public String displayName;          // "Anonymous" if the user opted out
    public String faculty;
    public String residentialCollege;
    public long progress;
    public Timestamp joinedAt;

    public ChallengeParticipant() { }
}
