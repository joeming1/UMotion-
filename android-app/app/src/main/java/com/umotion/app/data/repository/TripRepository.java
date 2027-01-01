package com.umotion.app.data.repository;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.model.Trip;

import java.util.List;

public class TripRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /**
     * Emission factor placeholder (kg CO2 per km) for replaced motorised trips.
     * Replace with your team's cited source before final submission.
     */
    private static final double DEFAULT_CO2_KG_PER_KM = 0.0;

    /** False while the factor above is a placeholder: My impact then hides the CO2 card. */
    public static final boolean HAS_CO2_FACTOR = DEFAULT_CO2_KG_PER_KM > 0;

    /** A walk in the rain counts as "kept dry" if at least this much of the route is covered. */
    static final int DRY_COVERED_PERCENT = 50;

    /** FR-18: called when the user taps "I walked this route" (route screen, Member 3). */
    public void logTrip(Trip trip, DataCallback<Void> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }
        if (trip == null) {
            callback.onError(new IllegalArgumentException("Trip cannot be null."));
            return;
        }
        if (trip.distanceKm < 0) {
            callback.onError(new IllegalArgumentException("Distance cannot be negative."));
            return;
        }
        if (trip.completedAt == null) {
            trip.completedAt = Timestamp.now();
        }

        db.collection(FirestorePaths.USERS)
                .document(uid)
                .collection(FirestorePaths.TRIPS)
                .document()
                .set(trip)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(callback::onError);
    }

    /** FR-18: totals for the "My impact" screen. */
    public void getImpactSummary(DataCallback<ImpactSummary> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }

        db.collection(FirestorePaths.USERS)
                .document(uid)
                .collection(FirestorePaths.TRIPS)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Trip> trips = snapshot.toObjects(Trip.class);
                    callback.onSuccess(calculateSummary(trips));
                })
                .addOnFailureListener(callback::onError);
    }

    /** Pure calculation helper so it can be unit-tested directly without Firestore. */
    public static ImpactSummary calculateSummary(List<Trip> trips) {
        ImpactSummary summary = new ImpactSummary();
        if (trips == null) {
            return summary;
        }

        for (Trip trip : trips) {
            summary.walkingTrips++;
            double dist = Math.max(0.0, trip.distanceKm);
            summary.kmWalked += dist;

            if ("RAIN".equalsIgnoreCase(trip.weather)
                    && trip.coveredPercent != null && trip.coveredPercent >= DRY_COVERED_PERCENT) {
                summary.dryTripsInRain++;
            }

            if (isMotorisedMode(trip.replacedMode)) {
                summary.motorisedTripsReplaced++;
                summary.estimatedCo2Kg += dist * DEFAULT_CO2_KG_PER_KM;
            }
        }
        return summary;
    }

    private static boolean isMotorisedMode(String mode) {
        if (mode == null) return false;
        String m = mode.toUpperCase();
        return m.equals("GRAB") || m.equals("CAR") || m.equals("BUS");
    }

    private String getCurrentUid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public static class ImpactSummary {
        public int walkingTrips;
        public double kmWalked;
        public int dryTripsInRain;          // trips taken on covered routes while raining
        public int motorisedTripsReplaced;  // self-reported
        public double estimatedCo2Kg;       // distance x emission factor (cited source)
    }
}