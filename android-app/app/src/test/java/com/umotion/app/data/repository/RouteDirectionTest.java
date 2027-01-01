package com.umotion.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.umotion.app.data.model.Route;

import org.junit.Test;

import java.util.Arrays;

/** Routes are stored once per pair of places: the way back needs its own steps. */
public class RouteDirectionTest {

    private static Route route() {
        Route route = new Route();
        route.id = "kk7-fsktm-fastest";
        route.fromPlaceId = "kk7";
        route.toPlaceId = "fsktm";
        route.label = "FASTEST";
        route.minutes = 5;
        route.distanceKm = 0.4;
        route.coveredPercent = 30;
        route.shadedPercent = 40;
        route.hasStairs = true;
        route.steps = Arrays.asList("Go up the stairs.", "Arrive at FSKTM.");
        route.stepsBack = Arrays.asList("Go down the stairs.", "Arrive at KK7.");
        return route;
    }

    @Test
    public void sameDirection_isUnchanged() {
        Route route = route();
        assertSame(route, route.startingFrom("kk7"));
    }

    @Test
    public void wayBack_swapsPlacesAndSteps_andKeepsTheRest() {
        Route back = route().startingFrom("fsktm");
        assertEquals("fsktm", back.fromPlaceId);
        assertEquals("kk7", back.toPlaceId);
        assertEquals(Arrays.asList("Go down the stairs.", "Arrive at KK7."), back.steps);
        assertEquals(Arrays.asList("Go up the stairs.", "Arrive at FSKTM."), back.stepsBack);
        assertEquals("kk7-fsktm-fastest", back.id);   // hazard reports use the id
        assertEquals("FASTEST", back.label);
        assertEquals(5, back.minutes);
        assertEquals(0.4, back.distanceKm, 0);
        assertEquals(30, back.coveredPercent);
        assertEquals(40, back.shadedPercent);
        assertEquals(true, back.hasStairs);
    }

    @Test
    public void unknownStart_isUnchanged() {
        Route route = route();
        assertSame(route, route.startingFrom("dtc"));
        assertSame(route, route.startingFrom(null));
    }
}
