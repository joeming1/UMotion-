package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.FreeSlot;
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

    /** FR-05: gaps of at least 15 min between classes on this date. Used by Members 4 and 5. */
    public void getFreeSlots(LocalDate date, DataCallback<List<FreeSlot>> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
