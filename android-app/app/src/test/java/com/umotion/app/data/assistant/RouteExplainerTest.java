package com.umotion.app.data.assistant;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TripQuery;
import com.umotion.app.data.model.Weather;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Fallback explanation (FR-15) and the prompts sent to the AI. Owner: Member 5. */
public class RouteExplainerTest {

    private static Route route(String label, long minutes, int covered, int shaded, boolean stairs) {
        Route r = new Route();
        r.id = "kk-a__fsktm__" + label;
        r.fromPlaceId = "kk-a";
        r.toPlaceId = "fsktm";
        r.label = label;
        r.minutes = minutes;
        r.distanceKm = 0.9;
        r.coveredPercent = covered;
        r.shadedPercent = shaded;
        r.hasStairs = stairs;
        return r;
    }

    private static Weather weather(Weather.Condition now) {
        Weather w = new Weather();
        w.now = now;
        w.nextHour = now;
        return w;
    }

    @Test
    public void rain_onCoveredRoute_saysCovered() {
        String text = RouteExplainer.explain(route("MOST_COVERED", 14, 80, 85, false),
                weather(Weather.Condition.RAIN), new TripQuery());
        assertTrue(text.contains("most covered"));
        assertTrue(text.contains("14 min"));
        assertTrue(text.contains("Rain is expected"));
        assertTrue(text.contains("no stairs"));
    }

    @Test
    public void rain_onOpenRoute_suggestsUmbrella() {
        String text = RouteExplainer.explain(route("FASTEST", 9, 20, 30, true),
                weather(Weather.Condition.RAIN), new TripQuery());
        assertTrue(text.contains("umbrella"));
        assertTrue(text.contains("with stairs"));
    }

    @Test
    public void overTimeLimit_isMentioned() {
        TripQuery q = new TripQuery();
        q.maxMinutes = 10;
        String text = RouteExplainer.explain(route("MOST_COVERED", 14, 80, 85, false),
                weather(Weather.Condition.CLEAR), q);
        assertTrue(text.contains("10-minute limit"));
    }

    @Test
    public void unknownWeather_isSaid() {
        String text = RouteExplainer.explain(route("FASTEST", 9, 20, 30, false), null, new TripQuery());
        assertTrue(text.contains("Weather info isn't available"));
    }

    @Test
    public void understandPrompt_listsPlacesAndQuestion_only() {
        Place p = new Place();
        p.id = "fsktm";
        p.name = "Faculty of Computer Science & Information Technology";
        p.aliases = Arrays.asList("FSKTM", "FCSIT");
        String prompt = AssistantPrompts.understand("  dari KK12 ke FSKTM  ", Collections.singletonList(p));
        assertTrue(prompt.contains("- fsktm: Faculty of Computer Science & Information Technology; FSKTM, FCSIT"));
        assertTrue(prompt.contains("<<<dari KK12 ke FSKTM>>>"));
        assertTrue(prompt.contains(TripQueryValidator.UNKNOWN));
    }

    @Test
    public void explainPrompt_containsOnlyGivenFacts() {
        TripQuery q = new TripQuery();
        q.avoidRain = true;
        q.maxMinutes = 15;
        String prompt = AssistantPrompts.explain(route("MOST_COVERED", 14, 80, 85, false),
                weather(Weather.Condition.RAIN), q, "kk a to fsktm, hujan", "KK A", "FSKTM");
        assertTrue(prompt.contains("- Trip: KK A to FSKTM"));
        assertTrue(prompt.contains("- Walking time: 14 min (student's limit: 15 min)"));
        assertTrue(prompt.contains("- Distance: 0.9 km"));
        assertTrue(prompt.contains("- Under a roof: 80%"));
        assertTrue(prompt.contains("- Weather: rain now"));
        assertTrue(prompt.contains("stay dry"));
        assertFalse(prompt.contains("avoid the heat"));
    }

    @Test
    public void explainPromptCarriesClassFactsAndLanguageRule() {
        com.umotion.app.data.model.Route r = new com.umotion.app.data.model.Route();
        r.minutes = 14; r.distanceKm = 1.0; r.coveredPercent = 85;
        String p = AssistantPrompts.explain(r, null, new TripQuery(), "when to leave for class",
                "KK12", "FSKTM", "- Leave by: 1:41 PM");
        assertTrue(p.contains("Leave by: 1:41 PM"));
        assertTrue(p.contains("MAIN language"));
    }
}
