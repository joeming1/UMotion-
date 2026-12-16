package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.Badge;

import java.util.List;

/**
 * Owner: Member 6. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class BadgeRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-18: check badge rules after an activity is logged and award new ones. */
    public void checkAndAward(DataCallback<List<Badge>> newlyAwarded) {
        newlyAwarded.onError(notImplemented()); // TODO (Member 6)
    }

    /** FR-18: badges shown on the profile. */
    public void getMyBadges(DataCallback<List<Badge>> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
