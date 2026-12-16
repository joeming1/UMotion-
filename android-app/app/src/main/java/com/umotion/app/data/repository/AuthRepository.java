package com.umotion.app.data.repository;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.umotion.app.data.DataCallback;

/**
 * Owner: Member 1. The only class that talks to Firebase Auth.
 * Other modules only call {@link #getCurrentUid()}.
 */
public class AuthRepository {

    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    @Nullable
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    /** uid of the signed-in user, or null if signed out. */
    @Nullable
    public String getCurrentUid() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getUid();
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    public void login(String email, String password, DataCallback<FirebaseUser> callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> callback.onSuccess(result.getUser()))
                .addOnFailureListener(callback::onError);
    }

    // TODO (Member 1): FR-01 checks the UM email domain, sends the verification email,
    //  and creates the users/{uid} profile document.
    public void register(String email, String password, DataCallback<FirebaseUser> callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> callback.onSuccess(result.getUser()))
                .addOnFailureListener(callback::onError);
    }

    public void logout() {
        auth.signOut();
    }
}
