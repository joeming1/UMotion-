package com.umotion.app.data.model;

import com.google.firebase.firestore.DocumentId;

import java.util.ArrayList;
import java.util.List;

/** Document: places/{placeId}. Seeded campus places (firebase/seed). Read-only. Owner: Member 3. */
public class Place {

    @DocumentId public String id;
    public String name;
    public List<String> aliases = new ArrayList<>();   // e.g. "FSKTM", "KK8" (used by the AI assistant)
    public String type;                                // FACULTY / COLLEGE / LIBRARY / HALL / OTHER
    public Double lat;
    public Double lng;

    public Place() { }
}
