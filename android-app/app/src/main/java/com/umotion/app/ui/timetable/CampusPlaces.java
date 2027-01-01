package com.umotion.app.ui.timetable;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.Place;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The campus places from PlaceRepository, for the class form and the cards: a slot saves the
 * place's id, the screen shows its name. Owner: Member 2.
 */
final class CampusPlaces {

    /** Used when the places can't be loaded: ids are then shown and kept as they are. */
    static final CampusPlaces EMPTY = new CampusPlaces(Collections.emptyList());

    /** id -> name, in the repository's order (by name). */
    private final Map<String, String> namesById = new LinkedHashMap<>();

    CampusPlaces(List<Place> places) {
        for (Place place : places) {
            if (place.id != null && place.name != null && !place.name.trim().isEmpty()) {
                namesById.put(place.id, place.name.trim());
            }
        }
    }

    boolean isEmpty() {
        return namesById.isEmpty();
    }

    /** True if {@code id} is the id of a campus place. A place's name is not an id. */
    boolean hasId(@Nullable String id) {
        return namesById.containsKey(id);
    }

    String[] names() {
        return new ArrayList<>(namesById.values()).toArray(new String[0]);
    }

    /** An unknown id is returned as it is. */
    @Nullable
    String nameOf(@Nullable String id) {
        String name = namesById.get(id);
        return name == null ? id : name;
    }

    /** The reverse of {@link #nameOf}. Unknown text is returned as it is, so editing keeps the id. */
    @Nullable
    String idOf(@Nullable String name) {
        for (Map.Entry<String, String> place : namesById.entrySet()) {
            if (place.getValue().equals(name)) {
                return place.getKey();
            }
        }
        return name;
    }

    /**
     * The place of a faculty in the course catalogue ("FACULTY OF ENGINEERING"), or null if it
     * isn't one of the campus places.
     * TODO (Member 2): look up the room code first, once Member 3 has a room -> building list.
     */
    @Nullable
    String idForFaculty(@Nullable String faculty) {
        if (faculty == null) {
            return null;
        }
        String wanted = simplify(faculty);
        for (Map.Entry<String, String> place : namesById.entrySet()) {
            if (simplify(place.getValue()).equals(wanted)) {
                return place.getKey();
            }
        }
        return null;
    }
    private static String simplify(String name) {
        return name.toUpperCase(Locale.ROOT).replace("&", " AND ").trim().replaceAll("\\s+", " ");
    }
}
