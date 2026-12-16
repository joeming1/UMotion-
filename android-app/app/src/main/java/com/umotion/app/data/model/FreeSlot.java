package com.umotion.app.data.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** A gap between classes, computed on the device (not stored). Owner: Member 2. */
public class FreeSlot {

    public final LocalDate date;
    public final LocalTime start;
    public final LocalTime end;

    public FreeSlot(LocalDate date, LocalTime start, LocalTime end) {
        this.date = date;
        this.start = start;
        this.end = end;
    }

    public long durationMinutes() {
        return java.time.Duration.between(start, end).toMinutes();
    }
}
