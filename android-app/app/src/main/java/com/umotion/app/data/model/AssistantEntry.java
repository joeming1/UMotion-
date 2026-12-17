package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/**
 * Document: users/{uid}/assistantHistory/{id}. One question to the AI assistant and its result.
 * Used for the history screen and for evaluating the AI (accuracy, response time). Owner: Member 5.
 */
public class AssistantEntry {

    @DocumentId public String id;
    public String question;
    public String fromPlaceId;
    public String toPlaceId;
    public String routeId;
    public String answer;
    public String source;          // AI / FALLBACK
    public long responseMs;
    public Timestamp createdAt;

    public AssistantEntry() { }
}
