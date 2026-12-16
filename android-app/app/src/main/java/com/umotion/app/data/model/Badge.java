package com.umotion.app.data.model;

import com.google.firebase.firestore.DocumentId;

/** Document: badges/{badgeId} (read-only definitions). Owner: Member 6. */
public class Badge {

    @DocumentId public String id;
    public String code;
    public String name;
    public String description;
    public String rule;

    public Badge() { }
}
