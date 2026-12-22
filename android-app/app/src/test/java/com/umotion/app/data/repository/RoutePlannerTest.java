package com.umotion.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/**
 * Unit tests for RoutePlanner (FR-09). Owner: Member 3.
 * Run in Android Studio (right-click this file > Run) or: ./gradlew testDebugUnitTest
 */
public class RoutePlannerTest {

    private final RoutePlanner planner = new RoutePlanner();

    @Test
    public void noRoutes_returnsNull() {
        assertNull(planner.choose(Collections.emptyList(), new Weather(),
                Collections.emptyList(), new UserProfile.Preferences(), null));
    }

    @Test
    public void nullInputs_handledSafely() {
        assertNull(planner.choose(null, null, null, null, null));

        Route r = route("r1", 8, 50, 50, false);
        Route chosen = planner.choose(Collections.singletonList(r), null, null, null, null);
        assertNotNull(chosen);
        assertEquals("r1", chosen.id);
    }

    @Test
    public void clearWeather_picksFastestRoute() {
        Route fast = route("fast", 7, 20, 30, false);
        Route covered = route("covered", 12, 90, 90, false);

        Route chosen = planner.choose(
                Arrays.asList(covered, fast),
                weather(Weather.Condition.CLEAR, Weather.Condition.CLEAR),
                Collections.emptyList(),
                prefs(true, true, false),
                null);

        assertNotNull(chosen);
        assertEquals("fast", chosen.id);
    }

    @Test
    public void rainNowOrNextHour_whenAvoidRain_picksMostCovered() {
        Route fast = route("fast", 7, 20, 95, false);
        Route covered = route("covered", 12, 85, 70, false);

        Route chosenNow = planner.choose(
                Arrays.asList(fast, covered),
                weather(Weather.Condition.RAIN, Weather.Condition.CLEAR),
                Collections.emptyList(),
                prefs(true, true, false),
                null);
        assertNotNull(chosenNow);
        assertEquals("covered", chosenNow.id);

        Route chosenNextHour = planner.choose(
                Arrays.asList(fast, covered),
                weather(Weather.Condition.CLEAR, Weather.Condition.RAIN),
                Collections.emptyList(),
                prefs(true, true, false),
                null);
        assertNotNull(chosenNextHour);
        assertEquals("covered", chosenNextHour.id);
    }

    @Test
    public void rain_whenNotAvoidingRain_picksFastest() {
        Route fast = route("fast", 7, 20, 30, false);
        Route covered = route("covered", 12, 85, 90, false);

        Route chosen = planner.choose(
                Arrays.asList(fast, covered),
                weather(Weather.Condition.RAIN, Weather.Condition.RAIN),
                Collections.emptyList(),
                prefs(false, true, false),
                null);

        assertNotNull(chosen);
        assertEquals("fast", chosen.id);
    }

    @Test
    public void hotWeather_whenAvoidHeat_picksMostShaded() {
        Route fast = route("fast", 7, 30, 30, false);
        Route shaded = route("shaded", 11, 40, 90, false);

        Route chosen = planner.choose(
                Arrays.asList(fast, shaded),
                weather(Weather.Condition.HOT, Weather.Condition.CLEAR),
                Collections.emptyList(),
                prefs(true, true, false),
                null);

        assertNotNull(chosen);
        assertEquals("shaded", chosen.id);
    }

    @Test
    public void hazardReport_dropsAffectedRoute() {
        Route fast = route("fast", 6, 90, 90, false);
        Route safe = route("safe", 10, 40, 40, false);

        HazardReport report = new HazardReport();
        report.routeId = "fast";

        Route chosen = planner.choose(
                Arrays.asList(fast, safe),
                weather(Weather.Condition.CLEAR, Weather.Condition.CLEAR),
                Collections.singletonList(report),
                prefs(true, true, false),
                null);

        assertNotNull(chosen);
        assertEquals("safe", chosen.id);
    }

    @Test
    public void allRoutesHaveHazards_returnsNull() {
        Route r1 = route("r1", 6, 90, 90, false);
        HazardReport report = new HazardReport();
        report.routeId = "r1";

        Route chosen = planner.choose(
                Collections.singletonList(r1),
                weather(Weather.Condition.CLEAR, Weather.Condition.CLEAR),
                Collections.singletonList(report),
                prefs(true, true, false),
                null);

        assertNull(chosen);
    }

    @Test
    public void maxMinutes_dropsTooLongRoutes() {
        Route shortRoute = route("short", 8, 20, 20, false);
        Route longCovered = route("long-covered", 15, 95, 95, false);

        Route chosen = planner.choose(
                Arrays.asList(longCovered, shortRoute),
                weather(Weather.Condition.RAIN, Weather.Condition.RAIN),
                Collections.emptyList(),
                prefs(true, true, false),
                10);

        assertNotNull(chosen);
        assertEquals("short", chosen.id);
    }

    @Test
    public void allRoutesExceedMaxMinutes_returnsNull() {
        Route r1 = route("r1", 12, 90, 90, false);

        Route chosen = planner.choose(
                Collections.singletonList(r1),
                weather(Weather.Condition.CLEAR, Weather.Condition.CLEAR),
                Collections.emptyList(),
                prefs(true, true, false),
                10);

        assertNull(chosen);
    }

    @Test
    public void avoidStairs_prefersStairFreeRoute() {
        Route stairsFast = route("stairs-fast", 5, 90, 90, true);
        Route flatSlower = route("flat-slower", 9, 40, 40, false);

        Route chosen = planner.choose(
                Arrays.asList(stairsFast, flatSlower),
                weather(Weather.Condition.CLEAR, Weather.Condition.CLEAR),
                Collections.emptyList(),
                prefs(true, true, true),
                null);

        assertNotNull(chosen);
        assertEquals("flat-slower", chosen.id);
    }

    @Test
    public void avoidStairs_whenOnlyStairRoutesExist_fallsBackToBestAvailable() {
        Route stairs1 = route("stairs-1", 6, 30, 30, true);
        Route stairs2 = route("stairs-2", 9, 80, 80, true);

        Route chosen = planner.choose(
                Arrays.asList(stairs1, stairs2),
                weather(Weather.Condition.CLEAR, Weather.Condition.CLEAR),
                Collections.emptyList(),
                prefs(true, true, true),
                null);

        assertNotNull(chosen);
        assertEquals("stairs-1", chosen.id);
    }

    private static Route route(String id, long minutes, int coveredPercent, int shadedPercent, boolean hasStairs) {
        Route r = new Route();
        r.id = id;
        r.fromPlaceId = "kk-a";
        r.toPlaceId = "fsktm";
        r.minutes = minutes;
        r.distanceKm = minutes * 0.08;
        r.coveredPercent = coveredPercent;
        r.shadedPercent = shadedPercent;
        r.hasStairs = hasStairs;
        return r;
    }

    private static Weather weather(Weather.Condition now, Weather.Condition nextHour) {
        Weather w = new Weather();
        w.now = now;
        w.nextHour = nextHour;
        return w;
    }

    private static UserProfile.Preferences prefs(boolean avoidRain, boolean avoidHeat, boolean avoidStairs) {
        UserProfile.Preferences p = new UserProfile.Preferences();
        p.avoidRain = avoidRain;
        p.avoidHeat = avoidHeat;
        p.avoidStairs = avoidStairs;
        return p;
    }
}
