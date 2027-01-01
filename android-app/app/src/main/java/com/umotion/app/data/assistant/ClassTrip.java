package com.umotion.app.data.assistant;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.TimetableSlot;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Timetable-aware helpers for the AI trip assistant. Owner: Member 5.
 * - Where is the student now? (the class they are in or just left, else their college)
 * - When should they leave for their next class?
 * Pure Java (no Android / Firebase), unit-tested in app/src/test.
 */
public final class ClassTrip {

    /** Minutes added on top of the walking time, so the student arrives a little early. */
    public static final int BUFFER_MINUTES = 5;
    /** Extra minutes when it rains or is very hot (slower walking, waiting under shelter). */
    public static final int BAD_WEATHER_EXTRA_MINUTES = 5;
    /** A class that ended longer ago than this no longer says where the student is. */
    public static final int RECENT_CLASS_MINUTES = 90;

    /** Also reads "9:05", like the timetable does. */
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");

    private ClassTrip() { }

    /** Why we picked the start place, so the screen can tell the student. */
    public enum StartReason { CURRENT_CLASS, COLLEGE }

    /** A guessed start place and why it was chosen. */
    public static final class Start {
        public final String placeId;
        public final StartReason reason;
        @Nullable public final String courseCode;   // for CURRENT_CLASS

        Start(String placeId, StartReason reason, @Nullable String courseCode) {
            this.placeId = placeId;
            this.reason = reason;
            this.courseCode = courseCode;
        }
    }

    /**
     * Best guess at where the student is now:
     *  1. the place of a class happening now, or one that ended in the last 90 minutes today;
     *  2. otherwise their residential college from the profile (matched to a place by name / alias).
     * Returns null if neither is known. {@code todaySlots} are today's classes only.
     * Online classes are skipped: they don't say where the student is.
     */
    @Nullable
    public static Start guessStart(@Nullable List<TimetableSlot> todaySlots,
                                   LocalTime now,
                                   @Nullable String residentialCollege,
                                   PlaceMatcher matcher) {
        TimetableSlot recent = null;
        LocalTime recentEnd = null;
        if (todaySlots != null) {
            for (TimetableSlot slot : todaySlots) {
                if (slot == null || slot.placeId == null || TimetableSlot.isOnline(slot)) continue;
                LocalTime start = parse(slot.startTime);
                LocalTime end = parse(slot.endTime);
                if (start == null || end == null || start.isAfter(now)) continue;
                boolean inProgress = !now.isAfter(end);
                boolean justEnded = !inProgress && !now.isAfter(end.plusMinutes(RECENT_CLASS_MINUTES));
                if ((inProgress || justEnded) && (recentEnd == null || end.isAfter(recentEnd))) {
                    recent = slot;
                    recentEnd = end;
                }
            }
        }
        if (recent != null) {
            return new Start(recent.placeId, StartReason.CURRENT_CLASS, recent.courseCode);
        }
        String college = matcher.resolve(residentialCollege);
        if (college == null && residentialCollege != null) {
            // Free text like "KK12 (Kolej Kediaman Za'ba)": look for any place named inside it.
            college = matcher.guess("from " + residentialCollege).fromPlaceId;
        }
        return college != null ? new Start(college, StartReason.COLLEGE, null) : null;
    }

    /** Leave-by time: class start − walking time − buffer (more in bad weather). */
    public static LocalTime leaveBy(LocalTime classStart, long walkMinutes, boolean badWeather) {
        long buffer = BUFFER_MINUTES + (badWeather ? BAD_WEATHER_EXTRA_MINUTES : 0);
        return classStart.minusMinutes(Math.max(0, walkMinutes) + buffer);
    }

    /** "HH:mm" → LocalTime, or null if missing / unreadable. */
    @Nullable
    public static LocalTime parse(@Nullable String hhmm) {
        if (hhmm == null) return null;
        try {
            return LocalTime.parse(hhmm.trim(), TIME_FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
