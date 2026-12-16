package com.umotion.app.data.model;

import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}/timetable/{slotId}. Owner: Member 2. Repeats every week. */
public class TimetableSlot {

    @DocumentId public String id;
    public String courseCode;
    public int dayOfWeek;      // 1 = Monday ... 7 = Sunday (java.time.DayOfWeek)
    public String startTime;   // HH:mm
    public String endTime;     // HH:mm
    public String location;    // e.g. faculty / building

    public TimetableSlot() { }
}
