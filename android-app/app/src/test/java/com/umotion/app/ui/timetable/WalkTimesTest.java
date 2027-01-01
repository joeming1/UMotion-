package com.umotion.app.ui.timetable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TimetableSlot;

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

    @Test
    public void startPlace_isThePlaceOfTheClassBefore() {
        TimetableSlot first = slotAt("fsktm");
        TimetableSlot second = slotAt("dtc");
        TimetableSlot third = slotAt("dtc");

        assertNull(WalkTimes.startPlace(Arrays.asList(first, second, third), first));
        assertEquals("fsktm", WalkTimes.startPlace(Arrays.asList(first, second, third), second));
        assertNull(WalkTimes.startPlace(Arrays.asList(first, second, third), third));   // same place
        assertNull(WalkTimes.startPlace(null, first));
    }

    @Test
    public void startPlace_isUnknownAfterAnOnlineClass() {
        TimetableSlot online = slotAt(TimetableSlot.ONLINE_PLACE_ID);
        TimetableSlot next = slotAt("dtc");

        assertNull(WalkTimes.startPlace(Arrays.asList(slotAt("fsktm"), online, next), next));
    }

    private static TimetableSlot slotAt(String placeId) {
        TimetableSlot slot = new TimetableSlot();
        slot.placeId = placeId;
        return slot;
    }

    private static Route route(long minutes) {
        Route route = new Route();
        route.minutes = minutes;
        return route;
    }
}
