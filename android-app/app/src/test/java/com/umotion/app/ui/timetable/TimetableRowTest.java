package com.umotion.app.ui.timetable;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.umotion.app.data.model.TimetableSlot;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Unit tests for TimetableRow.build (weekly list rows). Owner: Member 2. */
public class TimetableRowTest {

    @Test
    public void headingBeforeEachDay_onlyForDaysWithClasses() {
        TimetableSlot mon9 = slot(1, "09:00");
        TimetableSlot mon14 = slot(1, "14:00");
        TimetableSlot wed10 = slot(3, "10:00");

        List<TimetableRow> rows = TimetableRow.build(Arrays.asList(mon9, mon14, wed10));

        assertEquals(5, rows.size());
        assertDay(rows.get(0), 1);
        assertSame(mon9, rows.get(1).slot);
        assertSame(mon14, rows.get(2).slot);
        assertDay(rows.get(3), 3);          // no Tuesday heading: no classes that day
        assertSame(wed10, rows.get(4).slot);
    }

    @Test
    public void slotRowsKeepTheirDay() {
        List<TimetableRow> rows = TimetableRow.build(Arrays.asList(slot(5, "08:00")));

        assertEquals(TimetableRow.TYPE_SLOT, rows.get(1).type);
        assertEquals(5, rows.get(1).dayOfWeek);
    }

    @Test
    public void nullAndEmpty_giveNoRows() {
        assertEquals(0, TimetableRow.build(null).size());
        assertEquals(0, TimetableRow.build(Arrays.asList()).size());
    }

    @Test
    public void nullSlotsAreSkipped() {
        List<TimetableRow> rows = TimetableRow.build(Arrays.asList(null, slot(2, "09:00"), null));

        assertEquals(2, rows.size());
        assertDay(rows.get(0), 2);
    }

    @Test
    public void screen_showsTodayWithWalksThenTheWeek() {
        TimetableSlot first = slot(1, "09:00", "fsktm");
        TimetableSlot second = slot(1, "11:00", "dtc");
        TimetableSlot third = slot(1, "14:00", "dtc");
        TimetableSlot fourth = slot(1, "16:00", "engineering");
        List<TimetableSlot> today = Arrays.asList(first, second, third, fourth);

        List<TimetableRow> rows = TimetableRow.buildScreen(null, 1, today, today,
                Collections.singletonMap(WalkTimes.key("fsktm", "dtc"), 7L));

        assertTypes(rows, TimetableRow.TYPE_TODAY,
                TimetableRow.TYPE_SLOT, TimetableRow.TYPE_WALK,    // 7 min
                TimetableRow.TYPE_SLOT, TimetableRow.TYPE_WALK,    // same place
                TimetableRow.TYPE_SLOT, TimetableRow.TYPE_SLOT,    // walk not known: no row
                TimetableRow.TYPE_WEEK, TimetableRow.TYPE_DAY,
                TimetableRow.TYPE_SLOT, TimetableRow.TYPE_SLOT,
                TimetableRow.TYPE_SLOT, TimetableRow.TYPE_SLOT);
        assertEquals(7, rows.get(2).walkMinutes);
        assertEquals(0, rows.get(4).walkMinutes);
    }

    @Test
    public void screen_hasNoWalkToOrFromAnOnlineClass() {
        List<TimetableSlot> today = Arrays.asList(slot(1, "09:00", "fsktm"),
                slot(1, "11:00", TimetableSlot.ONLINE_PLACE_ID),
                slot(1, "14:00", TimetableSlot.ONLINE_PLACE_ID),   // not "in the same place"
                slot(1, "16:00", "dtc"));

        assertTypes(TimetableRow.buildScreen(null, 1, today, null, Collections.emptyMap()),
                TimetableRow.TYPE_TODAY, TimetableRow.TYPE_SLOT, TimetableRow.TYPE_SLOT,
                TimetableRow.TYPE_SLOT, TimetableRow.TYPE_SLOT, TimetableRow.TYPE_WEEK);
    }

    @Test
    public void screen_saysWhenThereAreNoClassesToday() {
        List<TimetableRow> rows = TimetableRow.buildScreen(null, 2, Collections.emptyList(),
                Arrays.asList(slot(1, "09:00")), Collections.emptyMap());

        assertTypes(rows, TimetableRow.TYPE_TODAY, TimetableRow.TYPE_TODAY_NONE,
                TimetableRow.TYPE_WEEK, TimetableRow.TYPE_DAY, TimetableRow.TYPE_SLOT);
        assertEquals(2, rows.get(0).dayOfWeek);
    }

    @Test
    public void screen_startsWithTheNextClass() {
        TimetableSlot next = slot(1, "09:00");
        List<TimetableRow> rows = TimetableRow.buildScreen(next, 1, Arrays.asList(next),
                Arrays.asList(next), Collections.emptyMap());

        assertTypes(rows, TimetableRow.TYPE_NEXT, TimetableRow.TYPE_TODAY, TimetableRow.TYPE_SLOT,
                TimetableRow.TYPE_WEEK, TimetableRow.TYPE_DAY, TimetableRow.TYPE_SLOT);
        assertSame(next, rows.get(0).slot);
    }

    private static void assertTypes(List<TimetableRow> rows, int... types) {
        int[] actual = new int[rows.size()];
        for (int i = 0; i < actual.length; i++) {
            actual[i] = rows.get(i).type;
        }
        assertArrayEquals(types, actual);
    }

    private static TimetableSlot slot(int dayOfWeek, String startTime, String placeId) {
        TimetableSlot s = slot(dayOfWeek, startTime);
        s.placeId = placeId;
        return s;
    }

    private static void assertDay(TimetableRow row, int dayOfWeek) {
        assertEquals(TimetableRow.TYPE_DAY, row.type);
        assertEquals(dayOfWeek, row.dayOfWeek);
        assertNull(row.slot);
    }

    private static TimetableSlot slot(int dayOfWeek, String startTime) {
        TimetableSlot s = new TimetableSlot();
        s.dayOfWeek = dayOfWeek;
        s.startTime = startTime;
        return s;
    }
}
