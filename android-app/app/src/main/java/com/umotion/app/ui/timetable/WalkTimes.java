package com.umotion.app.ui.timetable;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TimetableSlot;

import java.util.List;

/** FR-05 and FR-06 helpers for walking between classes. Plain Java, unit-tested. Owner: Member 2. */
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

    /**
     * FR-06: where the trip to {@code next} starts: the place of the class before it today.
     * Null if it is the first class, or if the class before is online or in the same place.
     */
    @Nullable
    static String startPlace(@Nullable List<TimetableSlot> today, TimetableSlot next) {
        String previousPlace = null;
        if (today != null) {
            for (TimetableSlot slot : today) {
                if (slot == next) {
                    return previousPlace == null || previousPlace.equals(next.placeId)
                            ? null : previousPlace;
                }
                previousPlace = TimetableSlot.isOnline(slot) ? null : slot.placeId;
            }
        }
        return null;
    }
}
