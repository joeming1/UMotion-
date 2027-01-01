package com.umotion.app.data.model;

import com.google.firebase.firestore.DocumentId;

import java.util.ArrayList;
import java.util.List;

/**
 * Document: routes/{routeId}. A walking route between two places, measured by the team.
 * Routes can be walked in both directions. Read-only. Owner: Member 3.
 */
public class Route {

    @DocumentId public String id;
    public String fromPlaceId;
    public String toPlaceId;
    public String label;               // FASTEST / MOST_COVERED / ...
    public long minutes;               // walking time
    public double distanceKm;
    public int coveredPercent;         // 0-100, share of the route under a roof
    public int shadedPercent;          // 0-100, share under roof or tree shade
    public boolean hasStairs;
    public List<String> steps = new ArrayList<>();   // step-by-step directions

    public List<String> stepsBack = new ArrayList<>();   // the same walk from toPlaceId to fromPlaceId

    public Route() { }

    /**
     * This route as walked from {@code startPlaceId}. Each pair of places is stored once, so for the
     * way back the two places and the two lists of steps are swapped. The id stays the same.
     */
    public Route startingFrom(String startPlaceId) {
        if (startPlaceId == null || startPlaceId.equals(fromPlaceId) || !startPlaceId.equals(toPlaceId)) {
            return this;
        }
        Route back = new Route();
        back.id = id;
        back.fromPlaceId = toPlaceId;
        back.toPlaceId = fromPlaceId;
        back.label = label;
        back.minutes = minutes;
        back.distanceKm = distanceKm;
        back.coveredPercent = coveredPercent;
        back.shadedPercent = shadedPercent;
        back.hasStairs = hasStairs;
        back.steps = stepsBack;
        back.stepsBack = steps;
        return back;
    }

    /** True if this route connects the two places, in either direction. */
    public boolean connects(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return (a.equals(fromPlaceId) && b.equals(toPlaceId))
                || (a.equals(toPlaceId) && b.equals(fromPlaceId));
    }
}
