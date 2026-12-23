package com.umotion.app.ui.timetable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class TempPlacesTest {

    @Test
    public void everyName_convertsToAnIdAndBack() {
        for (String name : TempPlaces.names()) {
            assertEquals(name, TempPlaces.nameOf(TempPlaces.idOf(name)));
        }
        assertEquals("fsktm", TempPlaces.idOf("Faculty of Computer Science & Information Technology"));
    }

    @Test
    public void idForFaculty_guessesKnownFacultiesOnly() {
        assertEquals("fsktm",
                TempPlaces.idForFaculty("FACULTY OF COMPUTER SCIENCE AND INFORMATION TECHNOLOGY"));
        assertEquals("engineering", TempPlaces.idForFaculty("Faculty of Engineering"));
        assertNull(TempPlaces.idForFaculty("FACULTY OF LAW"));
        assertNull(TempPlaces.idForFaculty(null));
    }

    @Test
    public void unknownOrMissingValue_isKept() {
        assertEquals("kk-a", TempPlaces.nameOf("kk-a"));
        assertEquals("kk-a", TempPlaces.idOf("kk-a"));
        assertNull(TempPlaces.nameOf(null));
    }
}
