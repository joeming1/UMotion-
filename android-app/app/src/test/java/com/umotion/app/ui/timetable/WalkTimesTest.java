package com.umotion.app.ui.timetable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.umotion.app.data.model.Route;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class WalkTimesTest {

    @Test
    public void key_isTheSameInBothDirections() {
        assertEquals(WalkTimes.key("dtc", "fsktm"), WalkTimes.key("fsktm", "dtc"));
    }

    @Test
    public void shortestMinutes_picksTheQuickestRoute() {
        assertEquals(Long.valueOf(10),
                WalkTimes.shortestMinutes(Arrays.asList(route(14), null, route(10), route(0))));
    }

    @Test
    public void shortestMinutes_isNullWithoutRoutes() {
        assertNull(WalkTimes.shortestMinutes(null));
        assertNull(WalkTimes.shortestMinutes(Collections.emptyList()));
    }

    private static Route route(long minutes) {
        Route route = new Route();
        route.minutes = minutes;
        return route;
    }
}
