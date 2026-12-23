package com.umotion.app.ui.timetable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * UM course catalogue for the class form: every course and its weekly class sessions.
 * Read from assets/catalogue.tsv, which tools/make_catalogue.js makes once per semester.
 * Owner: Member 2.
 */
public final class CourseCatalog {

    public static final class Course {
        public final String code;
        public final String name;
        @Nullable public final String faculty;
        public final List<Session> sessions;

        Course(String code, String name, @Nullable String faculty, List<Session> sessions) {
            this.code = code;
            this.name = name;
            this.faculty = faculty;
            this.sessions = sessions;
        }

        /** The name for the class cards, e.g. "Introduction to Data Science "*/
        public String displayName() {
            return titleCase(name);
        }

        /** Shown in the course suggestions; the form uses it to find the picked course. */
        @NonNull
        @Override
        public String toString() {
            return code + " · " + name;
        }
    }

    /** One weekly class of a course, e.g. a tutorial on Monday 08:00-09:00 in MM3. */
    public static final class Session {
        /** LEC, TUT, LAB, PRA, SEM, ONL or REPROJECT (TimeEdit's activity codes). */
        public final String type;
        public final int dayOfWeek;      // 1 = Monday ... 7 = Sunday, like TimetableSlot
        public final String startTime;   // HH:mm
        public final String endTime;     // HH:mm
        /** TimeEdit room code, e.g. "DK1". "ONLINE" for online classes. */
        public final String room;
        /** Occ. Empty if TimeEdit gave none. */
        public final String groups;

        Session(String type, int dayOfWeek, String startTime, String endTime, String room, String groups) {
            this.type = type;
            this.dayOfWeek = dayOfWeek;
            this.startTime = startTime;
            this.endTime = endTime;
            this.room = room;
            this.groups = groups;
        }

        /** True for a class with no room on campus. */
        public boolean isOnline() {
            return "ONL".equals(type) || room.toUpperCase(Locale.ROOT).contains("ONLINE");
        }
    }

    private static final CourseCatalog EMPTY = new CourseCatalog(Collections.emptyMap());

    /** "Introduction to Data Science", not "Introduction To Data Science". */
    private static final Set<String> SMALL_WORDS = new HashSet<>(Arrays.asList(
            "a", "an", "and", "as", "at", "by", "for", "from", "in", "into", "of", "on", "or", "the",
            "to", "with", "dan", "di", "ke", "untuk"));
    /** Kept in capitals: Roman numerals and common short forms. */
    private static final Set<String> KEEP_CAPS = new HashSet<>(Arrays.asList(
            "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "IT", "ICT", "AI", "UI", "UX",
            "IOT", "UM", "3D", "2D"));

    /**
     * "INTRODUCTION TO DATA SCIENCE" -> "Introduction to Data Science". A word with a digit is left
     * as it is; so is text that isn't all capitals (someone already wrote it properly).
     */
    static String titleCase(@Nullable String text) {
        if (text == null || text.isEmpty() || !text.equals(text.toUpperCase(Locale.ROOT))) {
            return text == null ? "" : text;
        }
        String[] words = text.trim().split(" +");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            String bare = word.replaceAll("[^A-Za-z0-9]", "");
            String lower = word.toLowerCase(Locale.ROOT);
            if (i > 0) {
                out.append(' ');
            }
            if (KEEP_CAPS.contains(bare) || word.matches(".*\\d.*")) {
                out.append(word);
            } else if (i > 0 && SMALL_WORDS.contains(lower)) {
                out.append(lower);
            } else {
                out.append(capitalizeParts(lower));
            }
        }
        return out.toString();
    }

    /** "data-driven" -> "Data-Driven", "(advanced)" -> "(Advanced)". */
    private static String capitalizeParts(String lower) {
        StringBuilder out = new StringBuilder(lower.length());
        boolean startOfPart = true;
        for (char c : lower.toCharArray()) {
            out.append(startOfPart && Character.isLetter(c) ? Character.toUpperCase(c) : c);
            if (Character.isLetter(c)) {
                startOfPart = false;
            } else if (c == '-' || c == '/' || c == '(') {
                startOfPart = true;
            }
        }
        return out.toString();
    }

    /** By upper-case code, in file order (sorted by code). */
    private final Map<String, Course> courses;

    private CourseCatalog(Map<String, Course> courses) {
        this.courses = courses;
    }

    /** No courses: used when the file can't be read, so the form still works by hand. */
    public static CourseCatalog empty() {
        return EMPTY;
    }

    /**
     * Reads the catalogue.tsv format (see tools/make_catalogue.js). Comment lines (#), blank lines
     * and lines that don't fit the format are skipped, so one bad line doesn't lose the catalogue.
     */
    public static CourseCatalog parse(Reader source) throws IOException {
        Map<String, Course> courses = new LinkedHashMap<>();
        List<Session> sessions = null;   // sessions of the last course line

        BufferedReader reader = new BufferedReader(source);
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t", -1);
            if ("M".equals(f[0]) && f.length >= 3 && !f[1].trim().isEmpty()) {
                sessions = new ArrayList<>();
                String code = f[1].trim().toUpperCase(Locale.ROOT);
                String faculty = f.length > 3 && !f[3].trim().isEmpty() ? f[3].trim() : null;
                courses.put(code, new Course(code, f[2].trim(), faculty, sessions));
            } else if ("S".equals(f[0]) && f.length >= 6 && sessions != null) {
                Session session = parseSession(f);
                if (session != null) {
                    sessions.add(session);
                }
            }
        }
        return new CourseCatalog(Collections.unmodifiableMap(courses));
    }

    @Nullable
    private static Session parseSession(String[] f) {
        int day;
        try {
            day = Integer.parseInt(f[2].trim());
        } catch (NumberFormatException e) {
            return null;
        }
        String start = f[3].trim();
        String end = f[4].trim();
        if (day < 1 || day > 7 || !start.matches("\\d{2}:\\d{2}") || !end.matches("\\d{2}:\\d{2}")) {
            return null;
        }
        String groups = f.length > 6 ? f[6].trim() : "";
        return new Session(f[1].trim(), day, start, end, f[5].trim(), groups);
    }

    public int size() {
        return courses.size();
    }

    /** Every course, sorted by code. */
    public List<Course> all() {
        return new ArrayList<>(courses.values());
    }

    @Nullable
    public Course find(@Nullable String codeOrLabel) {
        String code = codeOf(codeOrLabel);
        return code.isEmpty() ? null : courses.get(code.toUpperCase(Locale.ROOT));
    }

    /**
     * The course code in the course box: "WIA1003 · COMPUTER SYSTEM ARCHITECTURE" (a picked
     * suggestion, see {@link Course#toString}) gives "WIA1003"; a typed code is returned trimmed.
     */
    public static String codeOf(@Nullable String text) {
        if (text == null) {
            return "";
        }
        int dot = text.indexOf(" · ");
        return (dot >= 0 ? text.substring(0, dot) : text).trim();
    }

    /**
     * Courses matching what the user typed, best first: code starts with it, then code contains it,
     * then name contains it. Fewer than 2 letters gives nothing (too many matches to be useful).
     */
    public List<Course> search(@Nullable String query, int limit) {
        List<Course> found = new ArrayList<>();
        if (query == null || query.trim().length() < 2 || limit <= 0) {
            return found;
        }
        String q = query.trim().toUpperCase(Locale.ROOT);
        List<Course> codeContains = new ArrayList<>();
        List<Course> nameContains = new ArrayList<>();
        for (Course course : courses.values()) {
            if (course.code.startsWith(q)) {
                found.add(course);
            } else if (course.code.contains(q)) {
                codeContains.add(course);
            } else if (course.name.toUpperCase(Locale.ROOT).contains(q)) {
                nameContains.add(course);
            }
        }
        found.addAll(codeContains);
        found.addAll(nameContains);
        return found.size() > limit ? new ArrayList<>(found.subList(0, limit)) : found;
    }
}
