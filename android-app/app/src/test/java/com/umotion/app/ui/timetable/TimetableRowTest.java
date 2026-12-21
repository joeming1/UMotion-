package com.umotion.app.ui.timetable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.umotion.app.data.model.TimetableSlot;

import org.junit.Test;

import java.util.Arrays;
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
