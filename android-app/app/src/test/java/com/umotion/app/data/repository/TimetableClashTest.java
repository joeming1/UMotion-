package com.umotion.app.data.repository;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.umotion.app.data.model.TimetableSlot;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** TimetableRepository.findClash: the overlap warning in the class form (FR-04). */
public class TimetableClashTest {

    private final TimetableSlot saved = slot("a", 1, "09:00", "11:00");
    private final List<TimetableSlot> slots = Collections.singletonList(saved);

    private static TimetableSlot slot(String id, int day, String start, String end) {
        TimetableSlot slot = new TimetableSlot();
        slot.id = id;
        slot.dayOfWeek = day;
        slot.startTime = start;
        slot.endTime = end;
        return slot;
    }

    @Test
    public void overlappingTimes_clash() {
        assertSame(saved, TimetableRepository.findClash(slots, slot(null, 1, "10:00", "12:00")));
        assertSame(saved, TimetableRepository.findClash(slots, slot(null, 1, "08:00", "09:30")));
        assertSame(saved, TimetableRepository.findClash(slots, slot(null, 1, "09:30", "10:00")));
        assertSame(saved, TimetableRepository.findClash(slots, slot(null, 1, "08:00", "12:00")));
        assertSame(saved, TimetableRepository.findClash(slots, slot("b", 1, "09:00", "11:00")));
    }

    @Test
    public void backToBackClasses_doNotClash() {
        assertNull(TimetableRepository.findClash(slots, slot(null, 1, "11:00", "12:00")));
        assertNull(TimetableRepository.findClash(slots, slot(null, 1, "08:00", "09:00")));
    }

    @Test
    public void otherDay_doesNotClash() {
        assertNull(TimetableRepository.findClash(slots, slot(null, 2, "09:00", "11:00")));
    }

    @Test
    public void editingAClass_doesNotClashWithItself() {
        assertNull(TimetableRepository.findClash(slots, slot("a", 1, "09:30", "11:30")));
    }

    @Test
    public void missingOrBadValues_areSkipped() {
        assertNull(TimetableRepository.findClash(null, saved));
        assertNull(TimetableRepository.findClash(slots, null));
        assertNull(TimetableRepository.findClash(slots, slot(null, 1, "", "11:00")));
        assertNull(TimetableRepository.findClash(
                Arrays.asList(null, slot("c", 1, null, "bad")), slot(null, 1, "09:00", "11:00")));
    }
}
