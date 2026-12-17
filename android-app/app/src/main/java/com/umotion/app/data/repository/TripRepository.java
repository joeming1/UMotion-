package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.Trip;

/**
 * Owner: Member 6. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class TripRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-18: called when the user taps "I walked this route" (route screen, Member 3). */
    public void logTrip(Trip trip, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    /** FR-18: totals for the "My impact" screen. */
    public void getImpactSummary(DataCallback<ImpactSummary> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    public static class ImpactSummary {
        public int walkingTrips;
        public double kmWalked;
        public int dryTripsInRain;          // trips taken on covered routes while raining
        public int motorisedTripsReplaced;  // self-reported
        public double estimatedCo2Kg;       // distance x emission factor (cited source)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
