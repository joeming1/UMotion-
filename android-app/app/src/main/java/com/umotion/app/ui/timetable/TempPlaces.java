package com.umotion.app.ui.timetable;

import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Temporary campus places for the class form. Owner: Member 2.
 * TODO (Member 2): delete this and use PlaceRepository.getPlaces() once Member 3 has built it.
 * The ids match firebase/seed/places.json, so classes saved now keep working afterwards.
 */
final class TempPlaces {

    // Same order in both arrays.
    private static final String[] IDS = {"fsktm", "engineering", "main-library", "dtc"};
    private static final String[] NAMES = {
            "Faculty of Computer Science & Information Technology",
            "Faculty of Engineering",
            "Main Library",
            "Dewan Tunku Canselor"
    };

    private TempPlaces() { }

    static String[] names() {
        return NAMES.clone();
    }

    /** "fsktm" -> its full name. An unknown id is returned as it is. */
    @Nullable
    static String nameOf(@Nullable String id) {
        return convert(id, IDS, NAMES);
    }

    /**
     * TODO (Member 2): look up the room code first, once Member 3 has a room -> building list.
     */
    @Nullable
    static String idForFaculty(@Nullable String faculty) {
        if (faculty == null) {
            return null;
        }
        String f = faculty.toUpperCase(Locale.ROOT);
        if (f.contains("COMPUTER SCIENCE")) {
            return "fsktm";
        }
        if (f.contains("ENGINEERING")) {
            return "engineering";
        }
        return null;
    }

    /** The reverse of {@link #nameOf}. Unknown text is returned as it is, so editing keeps the id. */
    @Nullable
    static String idOf(@Nullable String name) {
        return convert(name, NAMES, IDS);
    }

    @Nullable
    private static String convert(@Nullable String value, String[] from, String[] to) {
        for (int i = 0; i < from.length; i++) {
            if (from[i].equals(value)) {
                return to[i];
            }
        }
        return value;
    }
}
