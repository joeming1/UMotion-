package com.umotion.app.data.repository;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;

import java.util.List;

/**
 * FR-09: picks the best route for the current conditions. Owner: Member 3.
 * Pure Java (no Firebase), so it can be unit-tested in app/src/test.
 *
 * Suggested rules (agree them with the team, then write JUnit tests for each):
 *  1. Drop routes that have an active hazard report.
 *  2. Drop routes longer than maxMinutes (if given).
 *  3. If the weather is bad for walking (rain / heat) and the user avoids it,
 *     pick the route with the highest coveredPercent (heat: shadedPercent).
 *  4. Otherwise pick the fastest route.
 *  5. If the user avoids stairs, prefer routes without stairs.
 */
public class RoutePlanner {

    /** Returns the recommended route, or null if no route is usable. */
    @Nullable
    public Route choose(List<Route> routes,
                        Weather weather,
                        List<HazardReport> activeReports,
                        UserProfile.Preferences preferences,
                        @Nullable Integer maxMinutes) {
        // TODO (Member 3): implement the rules above.
        return routes.isEmpty() ? null : routes.get(0);
    }
}
