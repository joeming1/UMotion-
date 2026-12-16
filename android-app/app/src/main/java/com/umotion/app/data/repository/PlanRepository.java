package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.PlannedActivity;

import java.util.List;

/**
 * Owner: Member 2. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class PlanRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-05: plan an activity into a free slot. */
    public void plan(PlannedActivity activity, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    /** FR-06 */
    public void getPlanned(DataCallback<List<PlannedActivity>> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    /** FR-06: also creates an activity log via ActivityRepository. */
    public void complete(String plannedId, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    /** FR-06 */
    public void skip(String plannedId, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 2)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
