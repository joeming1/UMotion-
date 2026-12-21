package com.umotion.app.data.repository;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.model.TimetableSlot;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Owner: Member 2. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class TimetableRepository {

    /** UM is in Malaysia: "now" is always campus time, whatever the phone's time zone is. */
    public static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Kuala_Lumpur");

    /** Accepts "09:00" and also "9:00", in case a slot was saved without zero-padding. */
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");

    /** How times are stored in Firestore: always zero-padded "HH:mm". */
    private static final DateTimeFormatter STORED_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    /** Weekly order: Monday first, then by start time. Slots with a bad start time go last. */
    private static final Comparator<TimetableSlot> WEEK_ORDER =
            Comparator.comparingInt((TimetableSlot s) -> s.dayOfWeek)
                    .thenComparing(s -> parseTime(s.startTime),
                            Comparator.nullsLast(Comparator.naturalOrder()));

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-04: all of the user's weekly slots, sorted by day (Mon first) then start time. */
    public void getSlots(DataCallback<List<TimetableSlot>> callback) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }

        db.collection(FirestorePaths.USERS)
                .document(uid)
                .collection(FirestorePaths.TIMETABLE)
                .get()
                .addOnSuccessListener(snapshot ->
                        callback.onSuccess(sortByWeek(snapshot.toObjects(TimetableSlot.class))))
                .addOnFailureListener(callback::onError);
    }

    /**
     * FR-04: add (id == null) or update a slot.
     * The slot is checked first (see {@link #validateSlot}) and its times are saved as "HH:mm".
     * After a successful add, {@code slot.id} holds the new document id.
     */
    public void saveSlot(TimetableSlot slot, DataCallback<Void> callback) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }
        String problem = validateSlot(slot);
        if (problem != null) {
            callback.onError(new IllegalArgumentException(problem));
            return;
        }

        slot.courseCode = slot.courseCode.trim();
        slot.placeId = slot.placeId.trim();
        slot.startTime = normalizeTime(slot.startTime);
        slot.endTime = normalizeTime(slot.endTime);

        CollectionReference timetable = db.collection(FirestorePaths.USERS)
                .document(uid)
                .collection(FirestorePaths.TIMETABLE);
        boolean isNew = slot.id == null || slot.id.trim().isEmpty();
        // @DocumentId keeps "id" out of the stored fields; the document name is the id.
        DocumentReference ref = isNew ? timetable.document() : timetable.document(slot.id);

        ref.set(slot)
                .addOnSuccessListener(unused -> {
                    slot.id = ref.getId();
                    callback.onSuccess(null);
                })
                .addOnFailureListener(callback::onError);
    }

    /** FR-04: delete one of the user's slots. Deleting a slot that no longer exists still succeeds. */
    public void deleteSlot(String slotId, DataCallback<Void> callback) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }
        if (slotId == null || slotId.trim().isEmpty()) {
            callback.onError(new IllegalArgumentException("Slot is missing."));
            return;
        }

        db.collection(FirestorePaths.USERS)
                .document(uid)
                .collection(FirestorePaths.TIMETABLE)
                .document(slotId.trim())
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(callback::onError);
    }

    /**
     * FR-05: classes on this date, in time order. Slots repeat weekly, so this is every slot
     * on the date's weekday. An empty list means no classes that day.
     */
    public void getSchedule(LocalDate date, DataCallback<List<TimetableSlot>> callback) {
        if (date == null) {
            callback.onError(new IllegalArgumentException("Date is missing."));
            return;
        }
        getSlots(new DataCallback<List<TimetableSlot>>() {
            @Override
            public void onSuccess(List<TimetableSlot> slots) {
                callback.onSuccess(scheduleFor(slots, date));
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }

    /**
     * FR-06 / FR-10 / FR-11: the next class from now (null if none today). Used by Member 4.
     * "Next" means the earliest class today that has not started yet, in campus time.
     * A class already in progress does not count. onSuccess(null) means no more classes today.
     */
    public void getNextClass(DataCallback<TimetableSlot> callback) {
        getSlots(new DataCallback<List<TimetableSlot>>() {
            @Override
            public void onSuccess(List<TimetableSlot> slots) {
                callback.onSuccess(pickNextClass(slots, LocalDateTime.now(CAMPUS_ZONE)));
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }

    // ---- Pure helpers (no Firebase), unit-tested in TimetableRepositoryTest ----

    /** Returns a new list sorted Monday first, then by start time. Null-safe. */
    public static List<TimetableSlot> sortByWeek(@Nullable List<TimetableSlot> slots) {
        List<TimetableSlot> sorted = new ArrayList<>();
        if (slots == null) {
            return sorted;
        }
        for (TimetableSlot slot : slots) {
            if (slot != null) {
                sorted.add(slot);
            }
        }
        sorted.sort(WEEK_ORDER);
        return sorted;
    }

    /**
     * The slots on {@code date}'s weekday, sorted by start time (bad start times last).
     * Null-safe: returns an empty list if there are no slots or no date.
     */
    public static List<TimetableSlot> scheduleFor(@Nullable List<TimetableSlot> slots,
                                                  @Nullable LocalDate date) {
        List<TimetableSlot> day = new ArrayList<>();
        if (slots == null || date == null) {
            return day;
        }
        int weekday = date.getDayOfWeek().getValue();   // 1 = Monday ... 7 = Sunday
        for (TimetableSlot slot : slots) {
            if (slot != null && slot.dayOfWeek == weekday) {
                day.add(slot);
            }
        }
        return sortByWeek(day);   // all on one day, so this sorts by start time
    }

    /**
     * The earliest slot on {@code now}'s weekday whose start time is at or after {@code now}.
     * Slots with a missing or unreadable start time are skipped. Returns null if none is left.
     */
    @Nullable
    public static TimetableSlot pickNextClass(@Nullable List<TimetableSlot> slots, LocalDateTime now) {
        if (slots == null) {
            return null;
        }
        int today = now.getDayOfWeek().getValue();   // 1 = Monday ... 7 = Sunday
        LocalTime timeNow = now.toLocalTime();

        TimetableSlot next = null;
        LocalTime nextStart = null;
        for (TimetableSlot slot : slots) {
            if (slot == null || slot.dayOfWeek != today) {
                continue;
            }
            LocalTime start = parseTime(slot.startTime);
            if (start == null || start.isBefore(timeNow)) {
                continue;
            }
            if (nextStart == null || start.isBefore(nextStart)) {
                next = slot;
                nextStart = start;
            }
        }
        return next;
    }

    /**
     * Checks a slot before it is saved. Returns a message to show the user, or null if it is OK.
     * Rules: course code and place are required, day is 1-7, both times are valid, end > start.
     */
    @Nullable
    public static String validateSlot(@Nullable TimetableSlot slot) {
        if (slot == null) {
            return "Slot is missing.";
        }
        if (slot.courseCode == null || slot.courseCode.trim().isEmpty()) {
            return "Course code is required.";
        }
        if (slot.dayOfWeek < 1 || slot.dayOfWeek > 7) {
            return "Pick a day from Monday to Sunday.";
        }
        LocalTime start = parseTime(slot.startTime);
        if (start == null) {
            return "Start time must be like 09:00.";
        }
        LocalTime end = parseTime(slot.endTime);
        if (end == null) {
            return "End time must be like 11:00.";
        }
        if (!end.isAfter(start)) {
            return "End time must be after the start time.";
        }
        if (slot.placeId == null || slot.placeId.trim().isEmpty()) {
            return "Pick the place where the class is held.";
        }
        return null;
    }

    /**
     * The first class that overlaps {@code slot} on the same day, or null if there is none.
     * Back-to-back classes (one ends at 11:00, the next starts at 11:00) don't overlap, and a slot
     * never clashes with its own saved copy. Slots with a bad time are skipped.
     */
    @Nullable
    public static TimetableSlot findClash(@Nullable List<TimetableSlot> slots,
                                          @Nullable TimetableSlot slot) {
        if (slots == null || slot == null) {
            return null;
        }
        LocalTime start = parseTime(slot.startTime);
        LocalTime end = parseTime(slot.endTime);
        if (start == null || end == null) {
            return null;
        }
        for (TimetableSlot other : slots) {
            if (other == null || other.dayOfWeek != slot.dayOfWeek
                    || (slot.id != null && slot.id.equals(other.id))) {
                continue;
            }
            LocalTime otherStart = parseTime(other.startTime);
            LocalTime otherEnd = parseTime(other.endTime);
            if (otherStart != null && otherEnd != null
                    && start.isBefore(otherEnd) && otherStart.isBefore(end)) {
                return other;
            }
        }
        return null;
    }

    /** "9:00" -> "09:00". Returns null if the time is missing or invalid. */
    @Nullable
    public static String normalizeTime(@Nullable String text) {
        LocalTime time = parseTime(text);
        return time == null ? null : time.format(STORED_TIME_FORMAT);
    }

    /** "HH:mm" (or "H:mm") to LocalTime, or null if missing / invalid. */
    @Nullable
    static LocalTime parseTime(@Nullable String text) {
        if (text == null) {
            return null;
        }
        try {
            return LocalTime.parse(text.trim(), TIME_FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
