package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.UserProfile;

/**
 * Owner: Member 1. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class UserRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-03: load users/{uid}. */
    public void getProfile(DataCallback<UserProfile> callback) {
        callback.onError(notImplemented()); // TODO (Member 1)
    }

    /** FR-01 / FR-03: create or update users/{uid} (profile, preferences, home place). */
    public void saveProfile(UserProfile profile, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 1)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
