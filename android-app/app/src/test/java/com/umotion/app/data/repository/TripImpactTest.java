package com.umotion.app.data.repository;

import com.umotion.app.data.model.Trip;
import com.umotion.app.data.repository.TripRepository.ImpactSummary;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

/** Unit tests for TripRepository.calculateSummary (FR-18). Owner: Member 6. */
public class TripImpactTest {

    private static final double EPS = 1e-6;

    @Test
    public void nullOrEmptyList_returnsZeros() {
        ImpactSummary fromNull = TripRepository.calculateSummary(null);
        assertEquals(0, fromNull.walkingTrips);
        assertEquals(0.0, fromNull.kmWalked, EPS);
        assertEquals(0, fromNull.dryTripsInRain);
        assertEquals(0, fromNull.motorisedTripsReplaced);
        assertEquals(0.0, fromNull.estimatedCo2Kg, EPS);

        ImpactSummary fromEmpty = TripRepository.calculateSummary(Collections.emptyList());
        assertEquals(0, fromEmpty.walkingTrips);
        assertEquals(0.0, fromEmpty.kmWalked, EPS);
    }

    @Test
    public void mixedTrips_aggregatesCorrectly() {
        Trip t1 = makeTrip(1.2, "RAIN", "GRAB");
        Trip t2 = makeTrip(0.8, "rain", "CAR");
        Trip t3 = makeTrip(2.0, "CLEAR", "BUS");
        Trip t4 = makeTrip(0.5, "HOT", "WALK_ANYWAY");
        Trip t5 = makeTrip(1.0, "CLEAR", null);
        t1.coveredPercent = 90;
        t2.coveredPercent = 50;
        t3.coveredPercent = 100;   // covered, but it wasn't raining

        ImpactSummary summary = TripRepository.calculateSummary(
                Arrays.asList(t1, t2, t3, t4, t5)
        );

        assertEquals(5, summary.walkingTrips);
        assertEquals(5.5, summary.kmWalked, EPS);
        assertEquals(2, summary.dryTripsInRain);
        assertEquals(3, summary.motorisedTripsReplaced);
        assertEquals(0.472, summary.estimatedCo2Kg, EPS);   // 2.0 km by Grab and car; not the bus
    }

    @Test
    public void replacedBusTrip_savesNoCo2() {
        ImpactSummary summary = TripRepository.calculateSummary(
                Collections.singletonList(makeTrip(2.0, "CLEAR", "BUS")));

        assertEquals(1, summary.motorisedTripsReplaced);
        assertEquals(0.0, summary.estimatedCo2Kg, EPS);
    }

    @Test
    public void negativeDistance_isClampedToZero() {
        Trip bad = makeTrip(-3.5, "RAIN", "GRAB");
        bad.coveredPercent = 80;

        ImpactSummary summary = TripRepository.calculateSummary(
                Collections.singletonList(bad)
        );

        assertEquals(1, summary.walkingTrips);
        assertEquals(0.0, summary.kmWalked, EPS);
        assertEquals(1, summary.dryTripsInRain);
        assertEquals(1, summary.motorisedTripsReplaced);
    }

    @Test
    public void rainOnAMostlyUncoveredRoute_isNotKeptDry() {
        Trip open = makeTrip(1.0, "RAIN", "GRAB");
        open.coveredPercent = 49;
        Trip unknown = makeTrip(1.0, "RAIN", "GRAB");

        ImpactSummary summary = TripRepository.calculateSummary(Arrays.asList(open, unknown));

        assertEquals(2, summary.walkingTrips);
        assertEquals(0, summary.dryTripsInRain);
    }

    private Trip makeTrip(double distanceKm, String weather, String replacedMode) {
        Trip trip = new Trip();
        trip.distanceKm = distanceKm;
        trip.weather = weather;
        trip.replacedMode = replacedMode;
        return trip;
    }
}