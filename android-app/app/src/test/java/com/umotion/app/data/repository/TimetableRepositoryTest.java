package com.umotion.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.umotion.app.data.model.TimetableSlot;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Unit tests for TimetableRepository's pure helpers (FR-04, FR-05, FR-06). Owner: Member 2. */
public class TimetableRepositoryTest {

    // 2026-12-21 is a Monday (dayOfWeek = 1).
    private static final LocalDateTime MONDAY_10_00 = LocalDateTime.of(2026, 12, 21, 10, 0);

    // ---- pickNextClass ----

    @Test
    public void nullOrEmpty_returnsNull() {
        assertNull(TimetableRepository.pickNextClass(null, MONDAY_10_00));
        assertNull(TimetableRepository.pickNextClass(Collections.emptyList(), MONDAY_10_00));
    }

    @Test
    public void picksEarliestUpcomingClassToday_notListOrder() {
        TimetableSlot late = slot("C", 1, "16:00");
        TimetableSlot soon = slot("B", 1, "11:00");
        TimetableSlot mid = slot("D", 1, "14:00");

        assertSame(soon, TimetableRepository.pickNextClass(Arrays.asList(late, soon, mid), MONDAY_10_00));
    }

    @Test
    public void classAlreadyStarted_isSkipped() {
        TimetableSlot started = slot("A", 1, "09:00");
        TimetableSlot upcoming = slot("B", 1, "12:00");

        assertSame(upcoming, TimetableRepository.pickNextClass(Arrays.asList(started, upcoming), MONDAY_10_00));
    }

    @Test
    public void classStartingExactlyNow_counts() {
        TimetableSlot now = slot("A", 1, "10:00");

        assertSame(now, TimetableRepository.pickNextClass(Collections.singletonList(now), MONDAY_10_00));
    }

    @Test
    public void otherDaysAreIgnored() {
        TimetableSlot tuesday = slot("A", 2, "08:00");
        TimetableSlot sunday = slot("B", 7, "11:00");

        assertNull(TimetableRepository.pickNextClass(Arrays.asList(tuesday, sunday), MONDAY_10_00));
    }

    @Test
    public void noClassLeftToday_returnsNull() {
        TimetableSlot morning = slot("A", 1, "08:00");

        assertNull(TimetableRepository.pickNextClass(Collections.singletonList(morning), MONDAY_10_00));
    }

    @Test
    public void unpaddedTime_isParsed() {
        // "9:00" < "10:00" as times, even though "9:00" > "10:00" as strings.
        TimetableSlot unpadded = slot("A", 1, "9:00");
        TimetableSlot later = slot("B", 1, "11:00");

        LocalDateTime monday0830 = MONDAY_10_00.withHour(8).withMinute(30);
        assertSame(unpadded, TimetableRepository.pickNextClass(Arrays.asList(later, unpadded), monday0830));
    }

    @Test
    public void badOrMissingStartTime_isSkipped() {
        TimetableSlot broken = slot("A", 1, "soon");
        TimetableSlot missing = slot("B", 1, null);
        TimetableSlot ok = slot("C", 1, "15:00");

        assertSame(ok, TimetableRepository.pickNextClass(
                Arrays.asList(broken, null, missing, ok), MONDAY_10_00));
    }

    // ---- sortByWeek ----

    @Test
    public void sortByWeek_mondayFirstThenByTime() {
        TimetableSlot wed9 = slot("W9", 3, "09:00");
        TimetableSlot mon14 = slot("M14", 1, "14:00");
        TimetableSlot mon9 = slot("M9", 1, "9:00");
        TimetableSlot fri8 = slot("F8", 5, "08:00");

        List<TimetableSlot> sorted = TimetableRepository.sortByWeek(
                Arrays.asList(wed9, mon14, fri8, mon9));

        assertEquals(Arrays.asList(mon9, mon14, wed9, fri8), sorted);
    }

    @Test
    public void sortByWeek_nullSafe() {
        assertEquals(0, TimetableRepository.sortByWeek(null).size());
        assertEquals(1, TimetableRepository.sortByWeek(Arrays.asList(null, slot("A", 1, "09:00"))).size());
    }

    // ---- scheduleFor (getSchedule, FR-05) ----

    @Test
    public void scheduleFor_onlyThatWeekday_inTimeOrder() {
        TimetableSlot mon14 = slot("M14", 1, "14:00");
        TimetableSlot tue9 = slot("T9", 2, "09:00");
        TimetableSlot mon9 = slot("M9", 1, "9:00");
        TimetableSlot mon11 = slot("M11", 1, "11:00");

        List<TimetableSlot> monday = TimetableRepository.scheduleFor(
                Arrays.asList(mon14, tue9, mon9, mon11), MONDAY_10_00.toLocalDate());

        assertEquals(Arrays.asList(mon9, mon11, mon14), monday);
    }

    @Test
    public void scheduleFor_includesClassesAlreadyOver() {
        // Unlike pickNextClass, the day's schedule shows the whole day, not just what's left.
        TimetableSlot morning = slot("A", 1, "08:00");

        assertEquals(Collections.singletonList(morning), TimetableRepository.scheduleFor(
                Collections.singletonList(morning), MONDAY_10_00.toLocalDate()));
    }

    @Test
    public void scheduleFor_sunday_usesDaySeven() {
        TimetableSlot sunday = slot("S", 7, "10:00");
        LocalDate sundayDate = LocalDate.of(2026, 12, 27);

        assertEquals(Collections.singletonList(sunday), TimetableRepository.scheduleFor(
                Arrays.asList(slot("M", 1, "10:00"), sunday), sundayDate));
    }

    @Test
    public void scheduleFor_sameWeekdayAnyWeek() {
        // Slots repeat every week: a Monday two weeks later gets the same classes.
        TimetableSlot mon = slot("M", 1, "10:00");
        LocalDate laterMonday = LocalDate.of(2027, 1, 4);

        assertEquals(Collections.singletonList(mon), TimetableRepository.scheduleFor(
                Collections.singletonList(mon), laterMonday));
    }

    @Test
    public void scheduleFor_noClassesThatDay_isEmpty() {
        assertEquals(0, TimetableRepository.scheduleFor(
                Collections.singletonList(slot("T", 2, "09:00")), MONDAY_10_00.toLocalDate()).size());
    }

    @Test
    public void scheduleFor_badStartTimeGoesLast() {
        TimetableSlot broken = slot("X", 1, "soon");
        TimetableSlot ok = slot("A", 1, "15:00");

        assertEquals(Arrays.asList(ok, broken), TimetableRepository.scheduleFor(
                Arrays.asList(broken, ok), MONDAY_10_00.toLocalDate()));
    }

    @Test
    public void scheduleFor_nullSafe() {
        assertEquals(0, TimetableRepository.scheduleFor(null, MONDAY_10_00.toLocalDate()).size());
        assertEquals(0, TimetableRepository.scheduleFor(
                Collections.singletonList(slot("A", 1, "09:00")), null).size());
        assertEquals(1, TimetableRepository.scheduleFor(
                Arrays.asList(null, slot("A", 1, "09:00")), MONDAY_10_00.toLocalDate()).size());
    }

    // ---- validateSlot / normalizeTime (saveSlot) ----

    @Test
    public void validSlot_passes() {
        assertNull(TimetableRepository.validateSlot(fullSlot("WIA2007", 1, "9:00", "11:00", "fsktm")));
    }

    @Test
    public void onlineSlot_passes() {
        assertNull(TimetableRepository.validateSlot(
                fullSlot("GIG1003", 1, "17:00", "19:00", TimetableSlot.ONLINE_PLACE_ID)));
    }

    @Test
    public void nullSlot_fails() {
        assertNotNull(TimetableRepository.validateSlot(null));
    }

    @Test
    public void missingCourseCode_fails() {
        assertNotNull(TimetableRepository.validateSlot(fullSlot(null, 1, "09:00", "11:00", "fsktm")));
        assertNotNull(TimetableRepository.validateSlot(fullSlot("   ", 1, "09:00", "11:00", "fsktm")));
    }

    @Test
    public void dayOutsideMondayToSunday_fails() {
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 0, "09:00", "11:00", "fsktm")));
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 8, "09:00", "11:00", "fsktm")));
        assertNull(TimetableRepository.validateSlot(fullSlot("A", 7, "09:00", "11:00", "fsktm")));
    }

    @Test
    public void badTimes_fail() {
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 1, null, "11:00", "fsktm")));
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 1, "09:00", "eleven", "fsktm")));
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 1, "25:00", "26:00", "fsktm")));
    }

    @Test
    public void endNotAfterStart_fails() {
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 1, "11:00", "09:00", "fsktm")));
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 1, "10:00", "10:00", "fsktm")));
    }

    @Test
    public void missingPlace_fails() {
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 1, "09:00", "11:00", null)));
        assertNotNull(TimetableRepository.validateSlot(fullSlot("A", 1, "09:00", "11:00", " ")));
    }

    @Test
    public void normalizeTime_zeroPads() {
        assertEquals("09:00", TimetableRepository.normalizeTime("9:00"));
        assertEquals("14:30", TimetableRepository.normalizeTime(" 14:30 "));
        assertNull(TimetableRepository.normalizeTime("later"));
        assertNull(TimetableRepository.normalizeTime(null));
    }

    private static TimetableSlot fullSlot(String courseCode, int dayOfWeek, String start,
                                          String end, String placeId) {
        TimetableSlot s = slot(courseCode, dayOfWeek, start);
        s.endTime = end;
        s.placeId = placeId;
        return s;
    }

    private static TimetableSlot slot(String courseCode, int dayOfWeek, String startTime) {
        TimetableSlot s = new TimetableSlot();
        s.id = courseCode;
        s.courseCode = courseCode;
        s.dayOfWeek = dayOfWeek;
        s.startTime = startTime;
        return s;
    }
}
