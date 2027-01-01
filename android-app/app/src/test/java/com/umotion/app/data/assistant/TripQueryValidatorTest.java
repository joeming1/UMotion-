package com.umotion.app.data.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.model.TripQuery;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** Checking the AI's answer before the app uses it (FR-13 / FR-15). Owner: Member 5. */
public class TripQueryValidatorTest {

    private final List<String> known = Arrays.asList("fsktm", "dtc", "main-library");

    @Test
    public void validAnswer_isKept() {
        TripQuery q = TripQueryValidator.validate("dtc", "fsktm", 12, true, false, known);
        assertEquals("dtc", q.fromPlaceId);
        assertEquals("fsktm", q.toPlaceId);
        assertEquals(Integer.valueOf(12), q.maxMinutes);
        assertTrue(q.avoidRain);
        assertFalse(q.avoidHeat);
        assertTrue(q.isComplete());
    }

    @Test
    public void inventedPlace_isDropped() {
        TripQuery q = TripQueryValidator.validate("mid-valley", "fsktm", 0, false, false, known);
        assertNull(q.fromPlaceId);
        assertEquals("fsktm", q.toPlaceId);
        assertFalse(q.isComplete());
    }

    @Test
    public void unknownOrBlank_isNull() {
        TripQuery q = TripQueryValidator.validate("UNKNOWN", " ", null, false, false, known);
        assertNull(q.fromPlaceId);
        assertNull(q.toPlaceId);
        assertNull(q.maxMinutes);
    }

    @Test
    public void sameStartAndDestination_asksForStart() {
        TripQuery q = TripQueryValidator.validate("dtc", "dtc", 0, false, false, known);
        assertNull(q.fromPlaceId);
        assertEquals("dtc", q.toPlaceId);
    }

    @Test
    public void silly_minutes_becomeNull() {
        assertNull(TripQueryValidator.validate("dtc", "fsktm", 0, false, false, known).maxMinutes);
        assertNull(TripQueryValidator.validate("dtc", "fsktm", -5, false, false, known).maxMinutes);
        assertNull(TripQueryValidator.validate("dtc", "fsktm", 999, false, false, known).maxMinutes);
    }

    @Test
    public void merge_fillsGapsFromFallback() {
        TripQuery ai = TripQueryValidator.validate("UNKNOWN", "fsktm", null, false, true, known);
        TripQuery local = TripQueryValidator.validate("dtc", "main-library", 10, true, false, known);
        TripQuery merged = TripQueryValidator.merge(ai, local);
        assertEquals("dtc", merged.fromPlaceId);
        assertEquals("fsktm", merged.toPlaceId);       // the AI's answer wins
        assertEquals(Integer.valueOf(10), merged.maxMinutes);
        assertTrue(merged.avoidRain);
        assertTrue(merged.avoidHeat);
    }

    @Test
    public void merge_neverMakesSameStartAndDestination() {
        TripQuery ai = TripQueryValidator.validate("UNKNOWN", "fsktm", null, false, false, known);
        TripQuery local = TripQueryValidator.validate("fsktm", null, null, false, false, known);
        TripQuery merged = TripQueryValidator.merge(ai, local);
        assertNull(merged.fromPlaceId);
        assertEquals("fsktm", merged.toPlaceId);
    }

    @Test
    public void mergeKeepsNextClassFromEither() {
        TripQuery ai = TripQueryValidator.validate(null, null, null, false, false, false,
                java.util.Arrays.asList("fsktm"));
        TripQuery local = new TripQuery();
        local.nextClass = true;
        assertTrue(TripQueryValidator.merge(ai, local).nextClass);
    }
}
