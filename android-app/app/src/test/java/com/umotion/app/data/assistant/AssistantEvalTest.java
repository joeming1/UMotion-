package com.umotion.app.data.assistant;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.TripQuery;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI evaluation baseline (Member 5): how well the offline fallback (PlaceMatcher, no AI) does on
 * firebase/eval/questions.json with the real seeded places. The AI's own score comes from
 * firebase/seed/evaluate.js, which reads what the app saved in assistantHistory.
 */
public class AssistantEvalTest {

    private static final Pattern STRING = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");

    @Test
    public void fallbackMatcherBaseline() throws IOException {
        File placesFile = find("firebase/seed/places.json");
        File questionsFile = find("firebase/eval/questions.json");
        assumeTrue("seed files not found", placesFile != null && questionsFile != null);

        PlaceMatcher matcher = new PlaceMatcher(readPlaces(read(placesFile)));
        int total = 0;
        int correct = 0;
        StringBuilder report = new StringBuilder("\nFallback (no AI) on the evaluation questions:\n");
        for (String item : objects(read(questionsFile))) {
            String question = field(item, "question");
            String from = field(item, "expectedFrom");
            String to = field(item, "expectedTo");
            if ("@profile".equals(from)) from = null;   // the app fills the start from the profile
            TripQuery q = matcher.guess(question);
            boolean ok = Objects.equals(from, q.fromPlaceId) && Objects.equals(to, q.toPlaceId);
            total++;
            if (ok) correct++;
            report.append(ok ? "  OK   " : "  MISS ").append(question)
                  .append("  →  ").append(q.fromPlaceId).append(" → ").append(q.toPlaceId).append('\n');
        }
        report.append(String.format("Fallback accuracy: %d/%d (%.0f%%)%n", correct, total, 100.0 * correct / total));
        System.out.println(report);
        assertTrue("fallback matcher got less than half right:" + report, correct * 2 >= total);
    }

    // ---- tiny readers for the two seed files (no JSON library in unit tests) ----

    private static File find(String path) {
        for (String prefix : new String[] {"../../", "../", ""}) {
            File f = new File(prefix + path);
            if (f.isFile()) return f;
        }
        return null;
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    /** The objects inside "items": [ ... ], one string each (these files have no nested objects). */
    private static List<String> objects(String json) {
        List<String> list = new ArrayList<>();
        int start = json.indexOf("\"items\"");
        Matcher m = Pattern.compile("\\{[^{}]*\\}").matcher(json);
        while (m.find()) {
            if (m.start() > start) list.add(m.group());
        }
        return list;
    }

    /** A string field, or null if it is missing or JSON null. */
    private static String field(String obj, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*(null|\"((?:[^\"\\\\]|\\\\.)*)\")").matcher(obj);
        return m.find() && m.group(2) != null ? m.group(2) : null;
    }

    private static List<Place> readPlaces(String json) {
        List<Place> places = new ArrayList<>();
        for (String obj : objects(json)) {
            Place p = new Place();
            p.id = field(obj, "id");
            p.name = field(obj, "name");
            Matcher arr = Pattern.compile("\"aliases\"\\s*:\\s*\\[([^\\]]*)\\]").matcher(obj);
            List<String> aliases = new ArrayList<>();
            if (arr.find()) {
                Matcher s = STRING.matcher(arr.group(1));
                while (s.find()) aliases.add(s.group(1));
            }
            p.aliases = aliases;
            if (p.id != null) places.add(p);
        }
        return places;
    }

}
