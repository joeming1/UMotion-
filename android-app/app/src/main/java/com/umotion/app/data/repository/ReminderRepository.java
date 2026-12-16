package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.UserProfile;

/**
 * Owner: Member 4. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class ReminderRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-11: stored in users/{uid}.reminderSettings */
    public void getSettings(DataCallback<UserProfile.ReminderSettings> callback) {
        callback.onError(notImplemented()); // TODO (Member 4)
    }

    /** FR-11 */
    public void updateSettings(UserProfile.ReminderSettings settings, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 4)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
