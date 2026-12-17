package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.TimetableSlot;

import java.time.LocalDate;
import java.util.List;

/**
 * Owner: Member 2. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class TimetableRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-04 */
    public void getSlots(DataCallback<List<TimetableSlot>> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    /** FR-04: add (id == null) or update a slot. */
    public void saveSlot(TimetableSlot slot, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    /** FR-04 */
    public void deleteSlot(String slotId, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    /** FR-05: classes on this date, in time order. */
    public void getSchedule(LocalDate date, DataCallback<List<TimetableSlot>> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    /** FR-06 / FR-10 / FR-11: the next class from now (null if none today). Used by Member 4. */
    public void getNextClass(DataCallback<TimetableSlot> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
