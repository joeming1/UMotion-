package com.umotion.app.data;

/**
 * All Firestore collection names in one place (see "Data model" in README.md).
 * Changing a name here affects other modules: agree in the group first.
 */
public final class FirestorePaths {

    private FirestorePaths() { }

    // Top-level collections
    public static final String USERS = "users";
    public static final String PLACES = "places";        // read-only, seeded
    public static final String ROUTES = "routes";        // read-only, seeded
    public static final String REPORTS = "reports";

    // Sub-collections under users/{uid}
    public static final String TIMETABLE = "timetable";
    public static final String TRIPS = "trips";
    public static final String ASSISTANT_HISTORY = "assistantHistory";

    // Sub-collection under reports/{reportId}
    public static final String CONFIRMATIONS = "confirmations";
}
