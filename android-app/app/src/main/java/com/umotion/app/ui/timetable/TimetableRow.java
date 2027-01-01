package com.umotion.app.ui.timetable;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.TimetableSlot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One row of the timetable screen: a heading, a lecture slot or a small note.
 * Plain Java (no Android), so {@link #build} and {@link #buildScreen} are unit-tested in TimetableRowTest. Owner: Member 2.
 */
public final class TimetableRow {

    public static final int TYPE_DAY = 0;
    public static final int TYPE_SLOT = 1;
    /** "Today" heading. */
    public static final int TYPE_TODAY = 2;
    /** "No classes today." */
    public static final int TYPE_TODAY_NONE = 3;
    /** Walking time between two of today's classes (see {@link #walkMinutes}). */
    public static final int TYPE_WALK = 4;
    /** "Every week" heading. */
    public static final int TYPE_WEEK = 5;
    /** Next class card with "Plan trip" (FR-06). */
    public static final int TYPE_NEXT = 6;

    public final int type;
    /** 1 = Monday ... 7 = Sunday. Set for days, slots and the Today heading. */
    public final int dayOfWeek;
    /** Only for TYPE_SLOT and TYPE_NEXT; null for the other rows. */
    @Nullable public final TimetableSlot slot;
    /** Only for TYPE_WALK; 0 = both classes are in the same place. */
    public final long walkMinutes;

    private TimetableRow(int type, int dayOfWeek, @Nullable TimetableSlot slot, long walkMinutes) {
        this.type = type;
        this.dayOfWeek = dayOfWeek;
        this.slot = slot;
        this.walkMinutes = walkMinutes;
    }

    public static TimetableRow day(int dayOfWeek) {
        return new TimetableRow(TYPE_DAY, dayOfWeek, null, 0);
    }

    public static TimetableRow slot(TimetableSlot slot) {
        return new TimetableRow(TYPE_SLOT, slot.dayOfWeek, slot, 0);
    }

    /**
     * The whole screen: the next class (FR-06), today's classes with the walking time between them (FR-05),
     * then the weekly timetable (FR-04).
     *
     * @param next        null = no more classes today, so no card
     * @param todayOfWeek 1 = Monday ... 7 = Sunday
     * @param walks       minutes by {@link WalkTimes#key}. A pair that isn't there gets no walk row.
     */
    public static List<TimetableRow> buildScreen(@Nullable TimetableSlot next, int todayOfWeek,
                                                 @Nullable List<TimetableSlot> today,
                                                 @Nullable List<TimetableSlot> week,
                                                 Map<String, Long> walks) {
        List<TimetableRow> rows = new ArrayList<>();
        if (next != null) {
            rows.add(new TimetableRow(TYPE_NEXT, next.dayOfWeek, next, 0));
        }
        rows.add(new TimetableRow(TYPE_TODAY, todayOfWeek, null, 0));
        if (today == null || today.isEmpty()) {
            rows.add(new TimetableRow(TYPE_TODAY_NONE, todayOfWeek, null, 0));
        } else {
            TimetableSlot previous = null;
            for (TimetableSlot slot : today) {
                Long minutes = previous == null ? null : walkBetween(previous, slot, walks);
                if (minutes != null) {
                    rows.add(new TimetableRow(TYPE_WALK, todayOfWeek, null, minutes));
                }
                rows.add(slot(slot));
                previous = slot;
            }
        }
        rows.add(new TimetableRow(TYPE_WEEK, 0, null, 0));
        rows.addAll(build(week));
        return rows;
    }

    /** 0 = same place, null = not known, or no walk because a class is online. */
    @Nullable
    private static Long walkBetween(TimetableSlot from, TimetableSlot to, Map<String, Long> walks) {
        if (from.placeId == null || to.placeId == null
                || TimetableSlot.isOnline(from) || TimetableSlot.isOnline(to)) {
            return null;
        }
        return from.placeId.equals(to.placeId) ? Long.valueOf(0)
                : walks.get(WalkTimes.key(from.placeId, to.placeId));
    }

    /**
     * Turns slots that are already sorted by week (see TimetableRepository.sortByWeek) into rows,
     * with a heading before the first slot of each day. Days with no classes get no heading.
     */
    public static List<TimetableRow> build(@Nullable List<TimetableSlot> sortedSlots) {
        List<TimetableRow> rows = new ArrayList<>();
        if (sortedSlots == null) {
            return rows;
        }
        int currentDay = -1;
        for (TimetableSlot slot : sortedSlots) {
            if (slot == null) {
                continue;
            }
            if (slot.dayOfWeek != currentDay) {
                currentDay = slot.dayOfWeek;
                rows.add(day(currentDay));
            }
            rows.add(slot(slot));
        }
        return rows;
    }
}
