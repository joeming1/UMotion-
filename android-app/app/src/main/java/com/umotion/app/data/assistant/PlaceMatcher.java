package com.umotion.app.data.assistant;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.TripQuery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * FR-15 fallback: understands a trip question WITHOUT the AI, by matching place names and
 * aliases in the text ("dari KK12 ke FSKTM", "library to fsktm, 10 min, hujan").
 * Used when the AI is unavailable, and to pre-fill the manual place picker.
 * Pure Java (no Android / Firebase), so it is unit-tested in app/src/test. Owner: Member 5.
 */
public final class PlaceMatcher {

    private static final Set<String> FROM_WORDS = new HashSet<>(Arrays.asList(
            "from", "frm", "dari", "start", "leaving", "leave"));
    private static final Set<String> TO_WORDS = new HashSet<>(Arrays.asList(
            "to", "ke", "pergi", "go", "towards", "reach", "sampai", "get", "nak", "pi"));
    /** Words skipped when looking at the word before a place ("to the library"). */
    private static final Set<String> FILLER_WORDS = new HashSet<>(Arrays.asList(
            "the", "my", "a", "an"));
    private static final Set<String> RAIN_WORDS = new HashSet<>(Arrays.asList(
            "rain", "raining", "rainy", "hujan", "wet", "basah", "umbrella", "payung",
            "storm", "ribut", "flood", "banjir"));
    private static final Set<String> HEAT_WORDS = new HashSet<>(Arrays.asList(
            "hot", "heat", "panas", "sun", "sunny", "terik", "sweaty", "berpeluh"));
    private static final Set<String> CLASS_WORDS = new HashSet<>(Arrays.asList(
            "class", "classes", "kelas", "lecture", "kuliah", "tutorial", "tuto", "lab"));
    private static final Pattern MINUTES = Pattern.compile(
            "(\\d{1,3})\\s*(?:min|mins|minute|minutes|minit|m)\\b");

    private final List<Place> places;

    public PlaceMatcher(List<Place> places) {
        this.places = places == null ? new ArrayList<>() : places;
    }

    /** Best guess at the trip in {@code question}. Fields it can't find stay null / false. */
    public TripQuery guess(@Nullable String question) {
        TripQuery query = new TripQuery();
        if (question == null) {
            return query;
        }
        String normalized = normalize(question);
        List<String> tokens = tokens(normalized);

        List<Mention> mentions = findMentions(tokens);
        assignDirections(mentions);
        for (Mention m : mentions) {
            if (m.role == Role.FROM && query.fromPlaceId == null) {
                query.fromPlaceId = m.placeId;
            } else if (m.role == Role.TO && query.toPlaceId == null) {
                query.toPlaceId = m.placeId;
            }
        }

        for (String token : tokens) {
            if (RAIN_WORDS.contains(token)) query.avoidRain = true;
            if (HEAT_WORDS.contains(token)) query.avoidHeat = true;
            if (CLASS_WORDS.contains(token)) query.nextClass = true;
        }
        Matcher minutes = MINUTES.matcher(normalized);
        if (minutes.find()) {
            int value = Integer.parseInt(minutes.group(1));
            if (value >= 1 && value <= TripQueryValidator.MAX_MINUTES) {
                query.maxMinutes = value;
            }
        }
        return query;
    }

    /** The place whose id, name or alias equals {@code text} (case-insensitive), or null. */
    @Nullable
    public String resolve(@Nullable String text) {
        if (text == null) return null;
        String wanted = normalize(text);
        if (wanted.isEmpty()) return null;
        for (Place place : places) {
            for (String term : termsOf(place)) {
                if (term.equals(wanted)) return place.id;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------

    private enum Role { FROM, TO, UNKNOWN }

    private static final class Mention {
        final String placeId;
        final int index;
        Role role = Role.UNKNOWN;

        Mention(String placeId, int index) {
            this.placeId = placeId;
            this.index = index;
        }
    }

    /** Each place mentioned in the question, in the order it appears (first mention only). */
    private List<Mention> findMentions(List<String> tokens) {
        List<Mention> mentions = new ArrayList<>();
        for (Place place : places) {
            int best = -1;
            int bestLength = 0;
            for (String term : termsOf(place)) {
                List<String> termTokens = tokens(term);
                int at = indexOf(tokens, termTokens);
                // Prefer the earliest match; for the same start, the longest term.
                if (at >= 0 && (best < 0 || at < best || (at == best && termTokens.size() > bestLength))) {
                    best = at;
                    bestLength = termTokens.size();
                }
            }
            if (best >= 0) {
                Mention mention = new Mention(place.id, best);
                mention.role = roleFromWordBefore(tokens, best);
                mentions.add(mention);
            }
        }
        mentions.sort((a, b) -> Integer.compare(a.index, b.index));
        return mentions;
    }

    private static Role roleFromWordBefore(List<String> tokens, int index) {
        int i = index - 1;
        while (i >= 0 && FILLER_WORDS.contains(tokens.get(i))) i--;
        if (i < 0) return Role.UNKNOWN;
        String before = tokens.get(i);
        if (FROM_WORDS.contains(before)) return Role.FROM;
        if (TO_WORDS.contains(before)) return Role.TO;
        return Role.UNKNOWN;
    }

    /**
     * Fills in roles the words didn't give: with one place it is the destination
     * ("how to get to FSKTM"); with two, the free one takes the role the other didn't
     * ("FSKTM ke KK12"), or the first is the start and the second the destination.
     */
    private static void assignDirections(List<Mention> mentions) {
        if (mentions.size() == 1) {
            Mention only = mentions.get(0);
            if (only.role == Role.UNKNOWN) only.role = Role.TO;
            return;
        }
        boolean hasFrom = false;
        boolean hasTo = false;
        for (Mention m : mentions) {
            if (m.role == Role.FROM) hasFrom = true;
            if (m.role == Role.TO) hasTo = true;
        }
        for (Mention m : mentions) {
            if (m.role != Role.UNKNOWN) continue;
            if (!hasFrom) {
                m.role = Role.FROM;
                hasFrom = true;
            } else if (!hasTo) {
                m.role = Role.TO;
                hasTo = true;
            }
        }
    }

    /** id, name and aliases of a place, normalized; terms shorter than 2 characters are ignored. */
    private static List<String> termsOf(Place place) {
        List<String> terms = new ArrayList<>();
        addTerm(terms, place.id);
        addTerm(terms, place.name);
        if (place.aliases != null) {
            for (String alias : place.aliases) addTerm(terms, alias);
        }
        return terms;
    }

    private static void addTerm(List<String> terms, @Nullable String raw) {
        if (raw == null) return;
        String term = normalize(raw);
        if (term.length() >= 2 && !terms.contains(term)) terms.add(term);
    }

    private static int indexOf(List<String> tokens, List<String> term) {
        if (term.isEmpty()) return -1;
        for (int i = 0; i + term.size() <= tokens.size(); i++) {
            if (tokens.subList(i, i + term.size()).equals(term)) return i;
        }
        return -1;
    }

    /** Lower case; "KK-A" and "kk a" both become "kk a"; "&" becomes "and". */
    static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }

    private static List<String> tokens(String normalized) {
        List<String> tokens = new ArrayList<>();
        for (String t : normalized.split(" ")) {
            if (!t.isEmpty()) tokens.add(t);
        }
        return tokens;
    }
}
