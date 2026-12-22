package com.umotion.app.data.repository;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * FR-09: picks the best route for the current conditions. Owner: Member 3.
 * Pure Java (no Firebase), so it can be unit-tested in app/src/test.
 *
 * Rules:
 *  1. Drop routes that have an active hazard report.
 *  2. Drop routes longer than maxMinutes (if given).
 *  3. If the user avoids stairs, prefer routes without stairs (falling back to stair routes if none exist).
 *  4. If the weather is bad for walking (rain / heat) and the user avoids it,
 *     pick the route with the highest coveredPercent (heat: shadedPercent).
 *  5. Otherwise pick the fastest route.
 */
public class RoutePlanner {

    /** Returns the recommended route, or null if no route is usable. */
    @Nullable
    public Route choose(@Nullable List<Route> routes,
                        @Nullable Weather weather,
                        @Nullable List<HazardReport> activeReports,
                        @Nullable UserProfile.Preferences preferences,
                        @Nullable Integer maxMinutes) {
        if (routes == null || routes.isEmpty()) {
            return null;
        }

        Set<String> hazardRouteIds = collectHazardRouteIds(activeReports);
        List<Route> candidates = new ArrayList<>();
        for (Route route : routes) {
            if (route == null) {
                continue;
            }
            if (route.id != null && hazardRouteIds.contains(route.id)) {
                continue;
            }
            if (maxMinutes != null && route.minutes > maxMinutes) {
                continue;
            }
            candidates.add(route);
        }

        if (candidates.isEmpty()) {
            return null;
        }

        UserProfile.Preferences prefs = preferences != null ? preferences : new UserProfile.Preferences();
        Weather currentWeather = weather != null ? weather : new Weather();

        if (prefs.avoidStairs) {
            List<Route> stairFree = new ArrayList<>();
            for (Route route : candidates) {
                if (!route.hasStairs) {
                    stairFree.add(route);
                }
            }
            if (!stairFree.isEmpty()) {
                candidates = stairFree;
            }
        }

        Comparator<Route> comparator = selectComparator(currentWeather, prefs);
        candidates.sort(comparator);
        return candidates.get(0);
    }

    private static Set<String> collectHazardRouteIds(@Nullable List<HazardReport> activeReports) {
        Set<String> hazardRouteIds = new HashSet<>();
        if (activeReports == null) {
            return hazardRouteIds;
        }
        for (HazardReport report : activeReports) {
            if (report != null && report.routeId != null) {
                hazardRouteIds.add(report.routeId);
            }
        }
        return hazardRouteIds;
    }

    private static Comparator<Route> selectComparator(Weather weather, UserProfile.Preferences prefs) {
        boolean isRain = weather.now == Weather.Condition.RAIN
                || weather.nextHour == Weather.Condition.RAIN;
        boolean isHot = weather.now == Weather.Condition.HOT
                || weather.nextHour == Weather.Condition.HOT;

        if (prefs.avoidRain && isRain) {
            return Comparator.comparingInt((Route r) -> r.coveredPercent).reversed()
                    .thenComparingLong(r -> r.minutes)
                    .thenComparing(Comparator.comparingInt((Route r) -> r.shadedPercent).reversed())
                    .thenComparingDouble(r -> r.distanceKm);
        }
        if (prefs.avoidHeat && isHot) {
            return Comparator.comparingInt((Route r) -> r.shadedPercent).reversed()
                    .thenComparingLong(r -> r.minutes)
                    .thenComparing(Comparator.comparingInt((Route r) -> r.coveredPercent).reversed())
                    .thenComparingDouble(r -> r.distanceKm);
        }
        return Comparator.comparingLong((Route r) -> r.minutes)
                .thenComparing(Comparator.comparingInt((Route r) -> r.coveredPercent).reversed())
                .thenComparingDouble(r -> r.distanceKm);
    }
}
