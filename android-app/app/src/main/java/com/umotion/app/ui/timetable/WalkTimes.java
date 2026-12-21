package com.umotion.app.ui.timetable;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.Route;

import java.util.List;

/** FR-05 helpers for the walking time between two classes. Plain Java, unit-tested. Owner: Member 2. */
final class WalkTimes {

    private WalkTimes() { }

    /** Map key for a pair of places. The order doesn't matter: routes work in both directions. */
    static String key(String placeA, String placeB) {
        return placeA.compareTo(placeB) <= 0 ? placeA + "|" + placeB : placeB + "|" + placeA;
    }

    /** Minutes of the quickest route, or null if there are no routes with a time. */
    @Nullable
    static Long shortestMinutes(@Nullable List<Route> routes) {
        Long shortest = null;
        if (routes != null) {
            for (Route route : routes) {
                if (route != null && route.minutes > 0
                        && (shortest == null || route.minutes < shortest)) {
                    shortest = route.minutes;
                }
            }
        }
        return shortest;
    }
}
