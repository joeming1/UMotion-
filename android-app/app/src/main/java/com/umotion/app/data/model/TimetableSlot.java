package com.umotion.app.data.model;

import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}/timetable/{slotId}. Owner: Member 2. Repeats every week. */
public class TimetableSlot {

    /** {@link #placeId} of an online class: there is nowhere to walk to. Not a document in places/. */
    public static final String ONLINE_PLACE_ID = "online";

    @DocumentId public String id;
    public String courseCode;
    public int dayOfWeek;      // 1 = Monday ... 7 = Sunday (java.time.DayOfWeek)
    public String startTime;   // HH:mm
    public String endTime;     // HH:mm
    public String placeId;     // places/{placeId}, or ONLINE_PLACE_ID

    public TimetableSlot() { }

    /** Static, so Firestore doesn't save it as a field. */
    public static boolean isOnline(TimetableSlot slot) {
        return slot != null && ONLINE_PLACE_ID.equals(slot.placeId);
    }
}
