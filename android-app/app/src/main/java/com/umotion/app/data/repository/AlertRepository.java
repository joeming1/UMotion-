package com.umotion.app.data.repository;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.model.UserProfile;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;

/**
 * Owner: Member 4. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class AlertRepository {

    /** Field name inside users/{uid}. */
    static final String FIELD_ALERT_SETTINGS = "alertSettings";

    /** Allowed range for "remind me N minutes before class". */
    public static final int MIN_MINUTES_BEFORE = 5;
    public static final int MAX_MINUTES_BEFORE = 120;

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");
    private static final DateTimeFormatter STORED_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /**
     * FR-12: stored in users/{uid}.alertSettings.
     * Returns the defaults from {@link UserProfile.AlertSettings} if nothing is saved yet.
     */
    public void getSettings(DataCallback<UserProfile.AlertSettings> callback) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }
        db.collection(FirestorePaths.USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    UserProfile.AlertSettings settings = snapshot.exists()
                            ? snapshot.get(FIELD_ALERT_SETTINGS, UserProfile.AlertSettings.class)
                            : null;
                    callback.onSuccess(settings != null ? settings : new UserProfile.AlertSettings());
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * FR-12: checks the settings (see {@link #validate}), saves the times as "HH:mm" and writes
     * only the alertSettings field, so the rest of the profile (Member 1) is left as it is.
     */
    public void updateSettings(UserProfile.AlertSettings settings, DataCallback<Void> callback) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Please sign in first."));
            return;
        }
        String problem = validate(settings);
        if (problem != null) {
            callback.onError(new IllegalArgumentException(problem));
            return;
        }
        settings.quietStart = normalizeTime(settings.quietStart);
        settings.quietEnd = normalizeTime(settings.quietEnd);

        db.collection(FirestorePaths.USERS)
                .document(uid)
                .set(Collections.singletonMap(FIELD_ALERT_SETTINGS, settings), SetOptions.merge())
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(callback::onError);
    }

    // ---- Pure helpers (no Firebase), unit-tested in AlertRepositoryTest ----

    /** Returns a message to show the user, or null if the settings are OK. */
    @Nullable
    public static String validate(@Nullable UserProfile.AlertSettings settings) {
        if (settings == null) {
            return "Settings are missing.";
        }
        if (settings.minutesBeforeClass < MIN_MINUTES_BEFORE
                || settings.minutesBeforeClass > MAX_MINUTES_BEFORE) {
            return "Pick between " + MIN_MINUTES_BEFORE + " and " + MAX_MINUTES_BEFORE
                    + " minutes before class.";
        }
        if (parseTime(settings.quietStart) == null || parseTime(settings.quietEnd) == null) {
            return "Quiet hours must be times like 22:00.";
        }
        return null;
    }

    /**
     * FR-11: true if {@code now} is inside quiet hours, so no alert should be posted.
     * Quiet hours can cross midnight (22:00 to 07:00). Start == end means no quiet hours.
     * Unreadable times also mean no quiet hours.
     */
    public static boolean isQuietTime(@Nullable UserProfile.AlertSettings settings, LocalTime now) {
        if (settings == null) {
            return false;
        }
        LocalTime start = parseTime(settings.quietStart);
        LocalTime end = parseTime(settings.quietEnd);
        if (start == null || end == null || start.equals(end)) {
            return false;
        }
        if (start.isBefore(end)) {
            return !now.isBefore(start) && now.isBefore(end);
        }
        return !now.isBefore(start) || now.isBefore(end);
    }

    /** "7:00" -> "07:00". Returns null if the time is missing or invalid. */
    @Nullable
    public static String normalizeTime(@Nullable String text) {
        LocalTime time = parseTime(text);
        return time == null ? null : time.format(STORED_TIME_FORMAT);
    }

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
