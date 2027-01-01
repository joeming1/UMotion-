package com.umotion.app.data.repository;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.model.UserProfile;

import java.util.Locale;

/**
 * Owner: Member 1. The only class that talks to Firebase Auth.
 * Other modules only call {@link #getCurrentUid()}.
 */
public class AuthRepository {

    public static final String UM_STUDENT_DOMAIN = "@siswa.um.edu.my";
    public static final String UM_STAFF_DOMAIN = "@um.edu.my";

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public static boolean isUmEmail(@Nullable String email) {
        if (email == null) {
            return false;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return normalized.endsWith(UM_STUDENT_DOMAIN) || normalized.endsWith(UM_STAFF_DOMAIN);
    }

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

    /** FR-01: register with a UM email, send verification email, and create users/{uid}. */
    public void register(String email, String password, DataCallback<FirebaseUser> callback) {
        register(email, password, "", "", "", "", callback);
    }

    /** FR-01: register with a UM email and initial profile details. */
    public void register(String email, String password, String firstName, String lastName,
                         String faculty, String residentialCollege,
                         DataCallback<FirebaseUser> callback) {
        if (!isUmEmail(email)) {
            callback.onError(new IllegalArgumentException(
                    "Please use a UM email (@siswa.um.edu.my or @um.edu.my)."));
            return;
        }
        auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        callback.onError(new IllegalStateException("Account creation failed."));
                        return;
                    }
                    user.sendEmailVerification();

                    String cleanFirst = firstName == null ? "" : firstName.trim();
                    String cleanLast = lastName == null ? "" : lastName.trim();
                    UserProfile profile = new UserProfile();
                    profile.email = user.getEmail();
                    profile.firstName = cleanFirst;
                    profile.lastName = cleanLast;
                    profile.displayName = (cleanFirst + " " + cleanLast).trim();
                    profile.faculty = faculty == null ? "" : faculty.trim();
                    profile.residentialCollege = residentialCollege == null ? "" : residentialCollege.trim();
                    profile.createdAt = Timestamp.now();

                    db.collection(FirestorePaths.USERS)
                            .document(user.getUid())
                            .set(profile, SetOptions.merge())
                            .addOnSuccessListener(unused -> callback.onSuccess(user))
                            .addOnFailureListener(callback::onError);
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Sign in with a Google ID token obtained via Credential Manager.
     * Restricted to UM email accounts (@siswa.um.edu.my or @um.edu.my).
     */
    public void signInWithGoogle(String idToken, DataCallback<FirebaseUser> callback) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        auth.signInWithCredential(credential)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        callback.onError(new IllegalStateException("Google sign-in failed."));
                        return;
                    }
                    if (!isUmEmail(user.getEmail())) {
                        auth.signOut();
                        callback.onError(new IllegalArgumentException(
                                "Only UM Google accounts (@siswa.um.edu.my or @um.edu.my) are allowed."));
                        return;
                    }
                    db.collection(FirestorePaths.USERS)
                            .document(user.getUid())
                            .get()
                            .addOnSuccessListener(snapshot -> {
                                if (snapshot.exists()) {
                                    callback.onSuccess(user);
                                    return;
                                }
                                UserProfile profile = new UserProfile();
                                profile.email = user.getEmail();
                                profile.displayName = user.getDisplayName() != null ? user.getDisplayName() : "";
                                profile.createdAt = Timestamp.now();
                                db.collection(FirestorePaths.USERS)
                                        .document(user.getUid())
                                        .set(profile, SetOptions.merge())
                                        .addOnSuccessListener(unused -> callback.onSuccess(user))
                                        .addOnFailureListener(callback::onError);
                            })
                            .addOnFailureListener(callback::onError);
                })
                .addOnFailureListener(callback::onError);
    }

    public void sendPasswordResetEmail(String email, DataCallback<Void> callback) {
        if (!isUmEmail(email)) {
            callback.onError(new IllegalArgumentException(
                    "Please enter a valid UM email (@siswa.um.edu.my or @um.edu.my)."));
            return;
        }
        auth.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(callback::onError);
    }

    public void changePassword(String currentPassword, String newPassword,
                               DataCallback<Void> callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            callback.onError(new IllegalStateException("Not signed in."));
            return;
        }
        if (newPassword == null || newPassword.length() < 8) {
            callback.onError(new IllegalArgumentException(
                    "New password must be at least 8 characters."));
            return;
        }
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPassword);
        user.reauthenticate(credential)
                .addOnSuccessListener(unused -> user.updatePassword(newPassword)
                        .addOnSuccessListener(v -> callback.onSuccess(null))
                        .addOnFailureListener(callback::onError))
                .addOnFailureListener(callback::onError);
    }

    public void logout() {
        auth.signOut();
    }
}
