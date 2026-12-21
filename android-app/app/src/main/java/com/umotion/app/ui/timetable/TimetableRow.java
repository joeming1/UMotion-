package com.umotion.app.ui.timetable;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.TimetableSlot;

import java.util.ArrayList;
import java.util.List;

/**
 * One row of the weekly list: either a day heading ("Monday") or a lecture slot.
 * Plain Java (no Android), so {@link #build} is unit-tested in TimetableRowTest. Owner: Member 2.
 */
public final class TimetableRow {

    public static final int TYPE_DAY = 0;
    public static final int TYPE_SLOT = 1;

    public final int type;
    /** 1 = Monday ... 7 = Sunday. Set for both row types. */
    public final int dayOfWeek;
    /** Only for TYPE_SLOT; null for a day heading. */
    @Nullable public final TimetableSlot slot;

    private TimetableRow(int type, int dayOfWeek, @Nullable TimetableSlot slot) {
        this.type = type;
        this.dayOfWeek = dayOfWeek;
        this.slot = slot;
    }

    public static TimetableRow day(int dayOfWeek) {
        return new TimetableRow(TYPE_DAY, dayOfWeek, null);
    }

    public static TimetableRow slot(TimetableSlot slot) {
        return new TimetableRow(TYPE_SLOT, slot.dayOfWeek, slot);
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
