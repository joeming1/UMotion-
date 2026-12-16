package com.umotion.app.data;

/**
 * All Firestore collection names in one place (README §6).
 * Never type a collection name as a string literal anywhere else.
 * Changing a name here is a shared change: follow README §8.
 */
public final class FirestorePaths {

    private FirestorePaths() { }

    // Top-level collections
    public static final String USERS = "users";
    public static final String CATALOGUE = "catalogue";
    public static final String BADGES = "badges";
    public static final String CHALLENGES = "challenges";

    // Sub-collections under users/{uid}
    public static final String TIMETABLE = "timetable";
    public static final String ACTIVITY_LOGS = "activityLogs";
    public static final String DAILY_STEPS = "dailySteps";
    public static final String PLANNED_ACTIVITIES = "plannedActivities";
    public static final String RECOMMENDATIONS = "recommendations";
    public static final String USER_BADGES = "badges";

    // Sub-collection under challenges/{challengeId}
    public static final String PARTICIPANTS = "participants";
}
