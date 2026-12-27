package com.umotion.app.data.assistant;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.TripQuery;

import java.util.Collection;

/**
 * Checks what the AI returned before the app uses it (the AI never gets the last word):
 * place ids must be real seeded places, start and destination must differ, and the time
 * limit must be sensible. Anything invalid becomes null, so the app falls back to the
 * manual place picker (FR-15). Pure Java, unit-tested. Owner: Member 5.
 */
public final class TripQueryValidator {

    /** What the AI answers when it can't tell which place the user means. */
    public static final String UNKNOWN = "UNKNOWN";
    /** Longest trip we accept, in minutes. Anything above is treated as "not mentioned". */
    public static final int MAX_MINUTES = 180;

    private TripQueryValidator() { }

    public static TripQuery validate(@Nullable String fromPlaceId,
                                     @Nullable String toPlaceId,
                                     @Nullable Number maxMinutes,
                                     boolean avoidRain,
                                     boolean avoidHeat,
                                     Collection<String> knownPlaceIds) {
        return validate(fromPlaceId, toPlaceId, maxMinutes, avoidRain, avoidHeat, false, knownPlaceIds);
    }

    public static TripQuery validate(@Nullable String fromPlaceId,
                                     @Nullable String toPlaceId,
                                     @Nullable Number maxMinutes,
                                     boolean avoidRain,
                                     boolean avoidHeat,
                                     boolean nextClass,
                                     Collection<String> knownPlaceIds) {
        TripQuery query = new TripQuery();
        query.nextClass = nextClass;
        query.fromPlaceId = knownOrNull(fromPlaceId, knownPlaceIds);
        query.toPlaceId = knownOrNull(toPlaceId, knownPlaceIds);
        if (query.fromPlaceId != null && query.fromPlaceId.equals(query.toPlaceId)) {
            // "From FSKTM to FSKTM" is not a trip: keep the destination, ask for the start.
            query.fromPlaceId = null;
        }
        if (maxMinutes != null) {
            int minutes = maxMinutes.intValue();
            query.maxMinutes = minutes >= 1 && minutes <= MAX_MINUTES ? minutes : null;
        }
        query.avoidRain = avoidRain;
        query.avoidHeat = avoidHeat;
        return query;
    }

    /** Copies anything {@code fallback} knows that {@code primary} doesn't. */
    public static TripQuery merge(TripQuery primary, TripQuery fallback) {
        TripQuery merged = new TripQuery();
        merged.fromPlaceId = primary.fromPlaceId != null ? primary.fromPlaceId : fallback.fromPlaceId;
        merged.toPlaceId = primary.toPlaceId != null ? primary.toPlaceId : fallback.toPlaceId;
        if (merged.fromPlaceId != null && merged.fromPlaceId.equals(merged.toPlaceId)) {
            merged.fromPlaceId = primary.fromPlaceId != null && !primary.fromPlaceId.equals(merged.toPlaceId)
                    ? primary.fromPlaceId : null;
        }
        merged.maxMinutes = primary.maxMinutes != null ? primary.maxMinutes : fallback.maxMinutes;
        merged.avoidRain = primary.avoidRain || fallback.avoidRain;
        merged.avoidHeat = primary.avoidHeat || fallback.avoidHeat;
        merged.nextClass = primary.nextClass || fallback.nextClass;
        return merged;
    }

    @Nullable
    private static String knownOrNull(@Nullable String id, Collection<String> knownPlaceIds) {
        if (id == null) return null;
        String trimmed = id.trim();
        if (trimmed.isEmpty() || UNKNOWN.equalsIgnoreCase(trimmed)) return null;
        return knownPlaceIds.contains(trimmed) ? trimmed : null;
    }
}
