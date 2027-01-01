package com.umotion.app.data.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.TripQuery;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** FR-15 fallback: understanding a question without the AI. Owner: Member 5. */
public class PlaceMatcherTest {

    private static Place place(String id, String name, String... aliases) {
        Place p = new Place();
        p.id = id;
        p.name = name;
        p.aliases = Arrays.asList(aliases);
        return p;
    }

    private final List<Place> places = Arrays.asList(
            place("fsktm", "Faculty of Computer Science & Information Technology", "FSKTM", "FCSIT"),
            place("main-library", "Main Library", "Library", "Perpustakaan Utama"),
            place("dtc", "Dewan Tunku Canselor", "DTC"),
            place("kk12", "Kolej Kediaman 12", "KK12", "KK 12"));

    private final PlaceMatcher matcher = new PlaceMatcher(places);

    @Test
    public void englishFromTo() {
        TripQuery q = matcher.guess("How do I walk from the library to FSKTM?");
        assertEquals("main-library", q.fromPlaceId);
        assertEquals("fsktm", q.toPlaceId);
    }

    @Test
    public void malayDestinationFirst() {
        TripQuery q = matcher.guess("Nak pergi DTC dari KK12 dalam 10 min");
        assertEquals("kk12", q.fromPlaceId);
        assertEquals("dtc", q.toPlaceId);
        assertEquals(Integer.valueOf(10), q.maxMinutes);
    }

    @Test
    public void noDirectionWords_firstIsStart() {
        TripQuery q = matcher.guess("FCSIT -> main library, hujan");
        assertEquals("fsktm", q.fromPlaceId);
        assertEquals("main-library", q.toPlaceId);
        assertTrue(q.avoidRain);
        assertFalse(q.avoidHeat);
    }

    @Test
    public void oneDirectionWord_otherPlaceTakesOtherRole() {
        TripQuery q = matcher.guess("FSKTM ke DTC");
        assertEquals("fsktm", q.fromPlaceId);
        assertEquals("dtc", q.toPlaceId);
    }

    @Test
    public void onlyOnePlace_isTheDestination() {
        TripQuery q = matcher.guess("how to get to DTC, panas gila");
        assertNull(q.fromPlaceId);
        assertEquals("dtc", q.toPlaceId);
        assertTrue(q.avoidHeat);
        assertFalse(q.isComplete());
    }

    @Test
    public void aliasWithSpace_andFullName() {
        TripQuery q = matcher.guess("from KK 12 to Dewan Tunku Canselor");
        assertEquals("kk12", q.fromPlaceId);
        assertEquals("dtc", q.toPlaceId);
    }

    @Test
    public void unknownPlaces_giveNothing() {
        TripQuery q = matcher.guess("from Mid Valley to KLCC");
        assertNull(q.fromPlaceId);
        assertNull(q.toPlaceId);
    }

    @Test
    public void wordsInsideOtherWords_dontMatch() {
        // "dtc" must not match inside another word, and "main" alone is not "Main Library".
        TripQuery q = matcher.guess("main road near adtcx");
        assertNull(q.fromPlaceId);
        assertNull(q.toPlaceId);
    }

    @Test
    public void minutesFormats() {
        assertEquals(Integer.valueOf(15), matcher.guess("library to dtc 15mins").maxMinutes);
        assertEquals(Integer.valueOf(5), matcher.guess("library to dtc in 5 minit").maxMinutes);
        assertNull(matcher.guess("library to dtc").maxMinutes);
        assertNull("over the limit is ignored", matcher.guess("library to dtc 500 min").maxMinutes);
    }

    @Test
    public void nullOrEmptyQuestion() {
        assertFalse(matcher.guess(null).isComplete());
        assertFalse(matcher.guess("").isComplete());
    }

    @Test
    public void resolve_matchesIdNameOrAlias() {
        assertEquals("fsktm", matcher.resolve("fcsit"));
        assertEquals("main-library", matcher.resolve("Main Library"));
        assertEquals("kk12", matcher.resolve("kk12"));
        assertNull(matcher.resolve("nowhere"));
    }
}
