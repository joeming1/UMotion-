package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}/trips/{tripId}. A walk the user completed. Owner: Member 6. */
public class Trip {

    @DocumentId public String id;
    public String routeId;
    public String fromPlaceId;
    public String toPlaceId;
    public double distanceKm;
    public String weather;         // RAIN / HOT / CLEAR at the time of the trip
    public String replacedMode;    // GRAB / CAR / BUS / WALK_ANYWAY / null (self-reported)
    public Timestamp completedAt;

    public Trip() { }
}
