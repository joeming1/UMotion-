package com.umotion.app.ui.timetable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/** Unit tests for CourseCatalog (reading catalogue.tsv and searching it). Owner: Member 2. */
public class CourseCatalogTest {

    private static final String SAMPLE = String.join("\n",
            "# comment line",
            "M\tWIA1002\tDATA STRUCTURE\tFACULTY OF COMPUTER SCIENCE AND INFORMATION TECHNOLOGY",
            "S\tLEC\t1\t10:00\t12:00\tDK1\t1,2",
            "S\tTUT\t3\t14:00\t15:00\tMM3\t2",
            "M\tWIC2008\tINTERNET OF THINGS\tFACULTY OF COMPUTER SCIENCE AND INFORMATION TECHNOLOGY",
            "S\tLEC\t2\t15:00\t16:00\tDK1\t",
            "S\tONL\t5\t20:00\t21:00\tONLINE\t1",
            "M\tKXEX1110\tBASIC ENGINEERING DATA ANALYSIS\tFACULTY OF ENGINEERING",
            "S\tLAB\t4\t09:00\t11:00\tLAB2\t3",
            "",
            "");

    private static CourseCatalog parse(String text) throws IOException {
        return CourseCatalog.parse(new StringReader(text));
    }

    @Test
    public void parse_readsCoursesAndTheirSessions() throws IOException {
        CourseCatalog catalog = parse(SAMPLE);

        assertEquals(3, catalog.size());
        CourseCatalog.Course course = catalog.find("WIA1002");
        assertNotNull(course);
        assertEquals("DATA STRUCTURE", course.name);
        assertEquals("FACULTY OF COMPUTER SCIENCE AND INFORMATION TECHNOLOGY", course.faculty);
        assertEquals(2, course.sessions.size());

        CourseCatalog.Session tutorial = course.sessions.get(1);
        assertEquals("TUT", tutorial.type);
        assertEquals(3, tutorial.dayOfWeek);
        assertEquals("14:00", tutorial.startTime);
        assertEquals("15:00", tutorial.endTime);
        assertEquals("MM3", tutorial.room);
        assertEquals("2", tutorial.groups);

        assertEquals("", catalog.find("WIC2008").sessions.get(0).groups);
    }

    @Test
    public void find_ignoresCaseAndSpaces() throws IOException {
        CourseCatalog catalog = parse(SAMPLE);
        assertNotNull(catalog.find("  wic2008 "));
        assertNull(catalog.find("WIC9999"));
        assertNull(catalog.find(null));
    }

    @Test
    public void codeOf_takesTheCodeFromAPickedSuggestion() throws IOException {
        CourseCatalog catalog = parse(SAMPLE);
        CourseCatalog.Course course = catalog.find("WIA1002");

        assertEquals("WIA1002 · DATA STRUCTURE", course.toString());
        assertEquals("WIA1002", CourseCatalog.codeOf(course.toString()));
        assertEquals("WIA1002", CourseCatalog.codeOf("  WIA1002 "));
        assertEquals("", CourseCatalog.codeOf(null));
        // find() accepts what the box shows after picking a suggestion
        assertEquals(course, catalog.find("WIA1002 · DATA STRUCTURE"));
    }

    @Test
    public void displayName_isTitleCase() throws IOException {
        assertEquals("Internet of Things", parse(SAMPLE).find("WIC2008").displayName());
        assertEquals("Introduction to Data Science", CourseCatalog.titleCase("INTRODUCTION TO DATA SCIENCE"));
        assertEquals("Of Mice and Men", CourseCatalog.titleCase("OF MICE AND MEN"));         // first word capital
        assertEquals("Mathematics II", CourseCatalog.titleCase("MATHEMATICS II"));           // Roman numeral
        assertEquals("Ethics in IT", CourseCatalog.titleCase("ETHICS IN IT"));
        assertEquals("Data-Driven Design (Advanced)", CourseCatalog.titleCase("DATA-DRIVEN DESIGN (ADVANCED)"));
        assertEquals("Level 1 Korean 1", CourseCatalog.titleCase("LEVEL 1 KOREAN 1"));
        assertEquals("Already Written", CourseCatalog.titleCase("Already Written"));        // left alone
        assertEquals("", CourseCatalog.titleCase(null));
    }

    @Test
    public void parse_skipsBrokenLines() throws IOException {
        CourseCatalog catalog = parse(String.join("\n",
                "S\tLEC\t1\t10:00\t12:00\tDK1\t1",       // session before any course
                "M\t\tNO CODE\tX",                       // course without a code
                "M\tWIA1002\tDATA STRUCTURE",            // no faculty: still fine
                "S\tLEC\t8\t10:00\t12:00\tDK1\t1",       // day 8
                "S\tLEC\tMon\t10:00\t12:00\tDK1\t1",     // day not a number
                "S\tLEC\t1\t10am\t12:00\tDK1\t1",        // bad time
                "S\tLEC\t1\t10:00",                      // too short
                "X\tsomething else",
                "S\tTUT\t2\t09:00\t10:00\tMM1"));        // no groups column: still fine

        assertEquals(1, catalog.size());
        CourseCatalog.Course course = catalog.find("WIA1002");
        assertNull(course.faculty);
        assertEquals(1, course.sessions.size());
        assertEquals("TUT", course.sessions.get(0).type);
        assertEquals("", course.sessions.get(0).groups);
    }

    @Test
    public void search_putsCodeMatchesBeforeNameMatches() throws IOException {
        CourseCatalog catalog = parse(SAMPLE);

        List<CourseCatalog.Course> found = catalog.search("data", 10);
        assertEquals(2, found.size());   // both by name
        assertEquals("WIA1002", found.get(0).code);
        assertEquals("KXEX1110", found.get(1).code);

        found = catalog.search("wi", 10);
        assertEquals("WIA1002", found.get(0).code);
        assertEquals("WIC2008", found.get(1).code);

        // "X1" is inside KXEX1110's code, not at the start
        assertEquals("KXEX1110", catalog.search("X1", 10).get(0).code);
    }

    @Test
    public void search_needsTwoLettersAndKeepsToTheLimit() throws IOException {
        CourseCatalog catalog = parse(SAMPLE);
        assertTrue(catalog.search("W", 10).isEmpty());
        assertTrue(catalog.search("  ", 10).isEmpty());
        assertTrue(catalog.search(null, 10).isEmpty());
        assertEquals(1, catalog.search("WI", 1).size());
        assertTrue(catalog.search("nothing like this", 10).isEmpty());
    }

    @Test
    public void isOnline_byTypeOrRoom() throws IOException {
        CourseCatalog catalog = parse(SAMPLE);
        assertTrue(catalog.find("WIC2008").sessions.get(1).isOnline());
        assertFalse(catalog.find("WIC2008").sessions.get(0).isOnline());
    }

    @Test
    public void empty_hasNoCourses() {
        assertEquals(0, CourseCatalog.empty().size());
        assertNull(CourseCatalog.empty().find("WIA1002"));
    }

    /** The real file in the app: it must read without losing courses. */
    @Test
    public void bundledCatalogue_reads() throws IOException {
        Path file = Paths.get("src/main/assets/catalogue.tsv");
        if (!Files.exists(file)) {
            return;   // run from another folder: nothing to check
        }
        long courseLines;
        try (java.util.stream.Stream<String> lines = Files.lines(file, StandardCharsets.UTF_8)) {
            courseLines = lines.filter(line -> line.startsWith("M\t")).count();
        }
        try (Reader reader = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
            CourseCatalog catalog = CourseCatalog.parse(reader);
            assertEquals(courseLines, catalog.size());
            assertTrue(catalog.size() > 1000);
        }
    }
}
