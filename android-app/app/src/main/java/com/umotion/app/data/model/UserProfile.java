package com.umotion.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** Document: users/{uid}. Owner: Member 1 (goals, preferences), Member 4 (reminderSettings). */
public class UserProfile {

    @DocumentId public String uid;
    public String email;
    public String displayName;
    public String faculty;
    public String residentialCollege;
    public boolean showOnLeaderboard = true;
    public Goals goals = new Goals();
    public Preferences preferences = new Preferences();
    public ReminderSettings reminderSettings = new ReminderSettings();
    public Timestamp createdAt;

    public UserProfile() { } // required by Firestore

    public static class Goals {
        public long dailySteps = 6000;
        public long weeklyActiveMin = 150;

        public Goals() { }
    }

    public static class Preferences {
        public String indoorOutdoor = "ANY";   // INDOOR / OUTDOOR / ANY
        public String intensity = "LIGHT";     // LIGHT / MODERATE / VIGOROUS
        public long preferredDurationMin = 20;

        public Preferences() { }
    }

    public static class ReminderSettings {
        public boolean enabled = true;
        public long thresholdMin = 120;
        public String quietStart = "22:00";    // HH:mm
        public String quietEnd = "07:00";

        public ReminderSettings() { }
    }
}
