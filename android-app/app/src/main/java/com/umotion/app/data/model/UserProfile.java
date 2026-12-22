package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}. Owner: Member 1 (profile, preferences), Member 4 (alertSettings). */
public class UserProfile {

    @DocumentId public String uid;
    public String email;
    public String firstName;
    public String lastName;
    public String displayName;
    public String faculty;
    public String residentialCollege;
    public Preferences preferences = new Preferences();
    public AlertSettings alertSettings = new AlertSettings();
    public Timestamp createdAt;

    public UserProfile() { } // required by Firestore

    public boolean isProfileComplete() {
        return firstName != null && !firstName.trim().isEmpty()
                && lastName != null && !lastName.trim().isEmpty();
    }

    public static class Preferences {
        public boolean avoidRain = true;
        public boolean avoidHeat = true;
        public boolean avoidStairs = false;

        public Preferences() { }
    }

    public static class AlertSettings {
        public boolean enabled = true;
        public long minutesBeforeClass = 20;
        public String quietStart = "22:00";   // HH:mm
        public String quietEnd = "07:00";

        public AlertSettings() { }
    }
}
