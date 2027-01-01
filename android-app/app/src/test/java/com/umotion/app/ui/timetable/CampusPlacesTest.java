package com.umotion.app.ui.timetable;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.model.Place;

import org.junit.Test;

import java.util.Arrays;

/** Unit tests for CampusPlaces (place ids and names). Owner: Member 2. */
public class CampusPlacesTest {

    private static final String FSKTM = "Faculty of Computer Science & Information Technology";

    private final CampusPlaces places = new CampusPlaces(Arrays.asList(
            place("fsktm", FSKTM),
            place("engineering", "Faculty of Engineering"),
            place("kk-a", "Residential College A")));

    @Test
    public void everyName_convertsToAnIdAndBack() {
        assertEquals(3, places.names().length);
        for (String name : places.names()) {
            assertEquals(name, places.nameOf(places.idOf(name)));
        }
        assertEquals("fsktm", places.idOf(FSKTM));
    }

    @Test
    public void unknownOrMissingValue_isKept() {
        assertEquals("old-place", places.nameOf("old-place"));
        assertEquals("old-place", places.idOf("old-place"));
        assertNull(places.nameOf(null));
        assertNull(places.idOf(null));
    }

    @Test
    public void hasId_acceptsOnlyKnownIds() {
        assertTrue(places.hasId("engineering"));
        assertFalse(places.hasId("Faculty of Engineering"));
        assertFalse(places.hasId("old-place"));
        assertFalse(places.hasId(null));
        assertFalse(CampusPlaces.EMPTY.hasId("engineering"));   // places not loaded yet
    }

    @Test
    public void idForFaculty_matchesCatalogueSpelling() {
        assertEquals("fsktm",
                places.idForFaculty("FACULTY OF COMPUTER SCIENCE AND INFORMATION TECHNOLOGY"));
        assertEquals("engineering", places.idForFaculty("FACULTY OF ENGINEERING"));
        assertNull(places.idForFaculty("FACULTY OF LAW"));
        assertNull(places.idForFaculty(null));
    }

    @Test
    public void placeWithoutIdOrName_isLeftOut() {
        CampusPlaces some = new CampusPlaces(Arrays.asList(
                place("a", null), place("b", " "), place(null, "C"), place("d", "D")));
        assertArrayEquals(new String[]{"D"}, some.names());
    }

    @Test
    public void empty_keepsIds() {
        assertTrue(CampusPlaces.EMPTY.isEmpty());
        assertEquals("fsktm", CampusPlaces.EMPTY.nameOf("fsktm"));
        assertEquals("fsktm", CampusPlaces.EMPTY.idOf("fsktm"));
        assertNull(CampusPlaces.EMPTY.idForFaculty("FACULTY OF ENGINEERING"));
    }

    private static Place place(String id, String name) {
        Place place = new Place();
        place.id = id;
        place.name = name;
        return place;
    }
}
