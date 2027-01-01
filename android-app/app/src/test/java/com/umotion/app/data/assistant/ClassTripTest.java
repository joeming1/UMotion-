package com.umotion.app.data.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.model.TripQuery;

import org.junit.Test;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Timetable-aware start place and leave-by time. Owner: Member 5. */
public class ClassTripTest {

    private static Place place(String id, String name, String... aliases) {
        Place p = new Place();
        p.id = id;
        p.name = name;
        p.aliases = Arrays.asList(aliases);
        return p;
    }

    private static TimetableSlot slot(String course, String start, String end, String placeId) {
        TimetableSlot s = new TimetableSlot();
        s.courseCode = course;
        s.dayOfWeek = 1;
        s.startTime = start;
        s.endTime = end;
        s.placeId = placeId;
        return s;
    }

    private final PlaceMatcher matcher = new PlaceMatcher(Arrays.asList(
            place("fsktm", "Faculty of Computer Science & Information Technology", "FSKTM"),
            place("dtc", "Dewan Tunku Canselor", "DTC"),
            place("kk12", "Kolej Kediaman 12", "KK12", "Za'ba")));

    @Test
    public void classInProgressIsTheStart() {
        List<TimetableSlot> today = Arrays.asList(
                slot("WIA2007", "10:00", "12:00", "fsktm"),
                slot("WIX1002", "14:00", "16:00", "dtc"));
        ClassTrip.Start s = ClassTrip.guessStart(today, LocalTime.of(11, 30), "KK12", matcher);
        assertEquals("fsktm", s.placeId);
        assertEquals(ClassTrip.StartReason.CURRENT_CLASS, s.reason);
        assertEquals("WIA2007", s.courseCode);
    }

    @Test
    public void classThatJustEndedIsTheStart() {
        List<TimetableSlot> today = Collections.singletonList(slot("WIA2007", "10:00", "12:00", "fsktm"));
        assertEquals("fsktm", ClassTrip.guessStart(today, LocalTime.of(12, 40), null, matcher).placeId);
    }

    @Test
    public void oldClassFallsBackToCollege() {
        List<TimetableSlot> today = Collections.singletonList(slot("WIA2007", "08:00", "09:00", "fsktm"));
        ClassTrip.Start s = ClassTrip.guessStart(today, LocalTime.of(15, 0), "KK12", matcher);
        assertEquals("kk12", s.placeId);
        assertEquals(ClassTrip.StartReason.COLLEGE, s.reason);
    }

    @Test
    public void onlineClassIsNotAPlace() {
        TimetableSlot online = slot("GIG1003", "11:00", "12:00", TimetableSlot.ONLINE_PLACE_ID);
        ClassTrip.Start s = ClassTrip.guessStart(
                Collections.singletonList(online), LocalTime.of(11, 30), "KK12", matcher);
        assertEquals("kk12", s.placeId);
        assertEquals(ClassTrip.StartReason.COLLEGE, s.reason);
        assertNull(ClassTrip.guessStart(
                Collections.singletonList(online), LocalTime.of(11, 30), null, matcher));
    }

    @Test
    public void onlineClassKeepsTheRecentClassOnCampus() {
        List<TimetableSlot> today = Arrays.asList(
                slot("WIA2007", "10:00", "11:00", "fsktm"),
                slot("GIG1003", "11:00", "12:00", TimetableSlot.ONLINE_PLACE_ID));
        assertEquals("fsktm", ClassTrip.guessStart(today, LocalTime.of(11, 30), "KK12", matcher).placeId);
    }

    @Test
    public void collegeFoundInsideFreeText() {
        ClassTrip.Start s = ClassTrip.guessStart(null, LocalTime.NOON,
                "KK12 (Kolej Kediaman Za'ba)", matcher);
        assertEquals("kk12", s.placeId);
    }

    @Test
    public void nothingKnownGivesNull() {
        assertNull(ClassTrip.guessStart(null, LocalTime.NOON, null, matcher));
        assertNull(ClassTrip.guessStart(null, LocalTime.NOON, "Somewhere else", matcher));
    }

    @Test
    public void leaveByAddsBufferAndBadWeather() {
        assertEquals(LocalTime.of(13, 41), ClassTrip.leaveBy(LocalTime.of(14, 0), 14, false));
        assertEquals(LocalTime.of(13, 36), ClassTrip.leaveBy(LocalTime.of(14, 0), 14, true));
    }

    @Test
    public void parseBadTimeIsNull() {
        assertNull(ClassTrip.parse("25:99"));
        assertNull(ClassTrip.parse(null));
        assertEquals(LocalTime.of(9, 5), ClassTrip.parse(" 09:05 "));
        assertEquals(LocalTime.of(9, 5), ClassTrip.parse("9:05"));
    }

    @Test
    public void matcherSpotsNextClassQuestions() {
        TripQuery q = matcher.guess("Bila nak gerak for my next class? hujan");
        assertTrue(q.nextClass);
        assertTrue(q.avoidRain);
        assertNull(q.fromPlaceId);
        assertFalse(matcher.guess("KK12 to FSKTM").nextClass);
    }
}
