package com.umotion.app.data.model;

import com.google.firebase.firestore.DocumentId;

/** Document: catalogue/{id}. Seeded with UM places (firebase/seed). Read-only in the app. */
public class CatalogueItem {

    @DocumentId public String id;
    public String name;
    public String category;            // WALK / RUN / CYCLE / GYM / STRETCH / STAIRS / SPORT
    public String locationName;
    public Double lat;
    public Double lng;
    public long defaultDurationMin;
    public String intensity;           // LIGHT / MODERATE / VIGOROUS
    public boolean indoor;

    public CatalogueItem() { }
}
