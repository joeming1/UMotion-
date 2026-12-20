package com.umotion.app.data.repository;

import androidx.annotation.NonNull;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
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
        String uid = auth.getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Not signed in"));
            return;
        }
        db.collection(FirestorePaths.USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        callback.onError(new IllegalStateException("Profile not found"));
                        return;
                    }
                    UserProfile profile = snapshot.toObject(UserProfile.class);
                    if (profile == null) {
                        callback.onError(new IllegalStateException("Could not read profile"));
                        return;
                    }
                    callback.onSuccess(profile);
                })
                .addOnFailureListener(callback::onError);
    }

    /** FR-01 / FR-03: create or update users/{uid} (profile, preferences, home place). */
    public void saveProfile(UserProfile profile, DataCallback<Void> callback) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Not signed in"));
            return;
        }
        if (profile.createdAt == null) {
            profile.createdAt = Timestamp.now();
        }
        db.collection(FirestorePaths.USERS)
                .document(uid)
                .set(profile, SetOptions.merge())
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(callback::onError);
    }

    /**
     * Creates a default users/{uid} document if it does not already exist
     * (used for first-time Google Sign-In).
     */
    public void createProfileIfMissing(@NonNull FirebaseUser user, DataCallback<Void> callback) {
        DocumentReference ref = db.collection(FirestorePaths.USERS).document(user.getUid());
        ref.get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        callback.onSuccess(null);
                        return;
                    }
                    UserProfile profile = new UserProfile();
                    profile.email = user.getEmail();
                    profile.displayName = user.getDisplayName() != null ? user.getDisplayName() : "";
                    profile.createdAt = Timestamp.now();
                    ref.set(profile, SetOptions.merge())
                            .addOnSuccessListener(unused -> callback.onSuccess(null))
                            .addOnFailureListener(callback::onError);
                })
                .addOnFailureListener(callback::onError);
    }
}
