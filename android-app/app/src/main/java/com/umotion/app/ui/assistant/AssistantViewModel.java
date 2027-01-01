package com.umotion.app.ui.assistant;

import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.assistant.ClassTrip;
import com.umotion.app.data.assistant.PlaceMatcher;
import com.umotion.app.data.assistant.RouteExplainer;
import com.umotion.app.data.assistant.TripQueryValidator;
import com.umotion.app.data.model.AssistantEntry;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.model.TripQuery;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;
import com.umotion.app.data.repository.AssistantRepository;
import com.umotion.app.data.repository.PlaceRepository;
import com.umotion.app.data.repository.ReportRepository;
import com.umotion.app.data.repository.RoutePlanner;
import com.umotion.app.data.repository.RouteRepository;
import com.umotion.app.data.repository.TimetableRepository;
import com.umotion.app.data.repository.UserRepository;
import com.umotion.app.data.repository.WeatherRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * FR-13 to FR-15. Owner: Member 5. Holds UI state for AssistantFragment; talks only to repositories.
 *
 * Flow for one question:
 *  1. AI turns the question into a TripQuery (place ids checked against the seeded places).
 *     If the AI fails, PlaceMatcher matches place names without AI.
 *  2. Fill the gaps from what the app knows about the student (profile + timetable, Members 1–2):
 *     "next class" → destination = next class's place; no start → the class they are in /
 *     just left, else their residential college.
 *  3. Still unknown → NEED_PLACES: the screen shows the manual picker.
 *  4. Load routes, weather, active reports, and let RoutePlanner (Member 3) choose.
 *     The AI never chooses or invents a route.
 *  5. For a class: leave-by time = class start − walk − buffer (more in bad weather).
 *  6. AI explains the chosen route; if it fails, RouteExplainer's template is used.
 *  7. Save the question and result to users/{uid}/assistantHistory for the AI evaluation.
 */
public class AssistantViewModel extends ViewModel {

    static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final AssistantRepository repository = new AssistantRepository();
    private final PlaceRepository placeRepository = new PlaceRepository();
    private final RouteRepository routeRepository = new RouteRepository();
    private final WeatherRepository weatherRepository = new WeatherRepository();
    private final ReportRepository reportRepository = new ReportRepository();
    private final UserRepository userRepository = new UserRepository();
    private final TimetableRepository timetableRepository = new TimetableRepository();
    private final RoutePlanner planner = new RoutePlanner();

    private final MutableLiveData<Resource<AssistantResult>> state = new MutableLiveData<>();
    private final MutableLiveData<List<Place>> places = new MutableLiveData<>();

    /** The last question, so a manual place pick keeps its time limit and rain / heat wishes. */
    @Nullable private String lastQuestion;
    @Nullable private TripQuery lastQuery;

    /** What the app knows about the student for one question (either part may be missing). */
    private static final class Context {
        @Nullable UserProfile profile;
        List<TimetableSlot> slots = Collections.emptyList();
        LocalDateTime now;
    }

    public LiveData<Resource<AssistantResult>> getState() {
        return state;
    }

    /** Campus places, for the manual picker. */
    public LiveData<List<Place>> getPlaces() {
        return places;
    }

    /** Loads the places once, so the picker is ready even before the first question. */
    public void loadPlaces() {
        if (places.getValue() == null) {
            withPlaces(new DataCallback<List<Place>>() {
                @Override public void onSuccess(List<Place> data) { }
                @Override public void onError(Exception e) { }
            });
        }
    }

    /** FR-13: the student typed (or said) a question. */
    public void ask(String question) {
        String trimmed = question == null ? "" : question.trim();
        if (trimmed.isEmpty()) {
            state.setValue(Resource.error("Type a question first, e.g. \"KK12 to FSKTM, hujan\"."));
            return;
        }
        long start = SystemClock.elapsedRealtime();
        lastQuestion = trimmed;
        state.setValue(Resource.loading());

        withPlaces(new DataCallback<List<Place>>() {
            @Override
            public void onSuccess(List<Place> placeList) {
                TripQuery local = new PlaceMatcher(placeList).guess(trimmed);
                repository.understand(trimmed, placeList, new DataCallback<TripQuery>() {
                    @Override
                    public void onSuccess(TripQuery fromAi) {
                        // The AI wins; names the matcher found fill any gaps.
                        onQuery(TripQueryValidator.merge(fromAi, local), true, false, start);
                    }

                    @Override
                    public void onError(Exception e) {
                        // FR-15: AI unavailable (offline, App Check, quota, timeout).
                        onQuery(local, false, false, start);
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                state.setValue(Resource.error("Couldn't load campus places: " + e.getMessage()));
            }
        });
    }

    /** FR-15: the student picked the places by hand. */
    public void askWithPlaces(@Nullable String fromPlaceId, @Nullable String toPlaceId) {
        if (fromPlaceId == null || toPlaceId == null) {
            state.setValue(Resource.error("Choose both a start and a destination."));
            return;
        }
        if (fromPlaceId.equals(toPlaceId)) {
            state.setValue(Resource.error("Start and destination are the same place."));
            return;
        }
        TripQuery query = new TripQuery();
        query.fromPlaceId = fromPlaceId;
        query.toPlaceId = toPlaceId;
        if (lastQuery != null) {
            query.maxMinutes = lastQuery.maxMinutes;
            query.avoidRain = lastQuery.avoidRain;
            query.avoidHeat = lastQuery.avoidHeat;
            query.nextClass = lastQuery.nextClass;
        }
        state.setValue(Resource.loading());
        onQuery(query, false, true, SystemClock.elapsedRealtime());
    }

    // ---------------------------------------------------------------------------------------

    private void onQuery(TripQuery query, boolean understoodByAi, boolean pickedByHand, long start) {
        loadContext(ctx -> resolve(query, ctx, understoodByAi, pickedByHand, start));
    }

    private interface ContextCallback {
        void onReady(Context ctx);
    }

    /** Profile and timetable are optional: if either fails, carry on without it. */
    private void loadContext(ContextCallback callback) {
        Context ctx = new Context();
        ctx.now = LocalDateTime.now(TimetableRepository.CAMPUS_ZONE);
        userRepository.getProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                ctx.profile = profile;
                loadSlots(ctx, callback);
            }

            @Override
            public void onError(Exception e) {
                loadSlots(ctx, callback);
            }
        });
    }

    private void loadSlots(Context ctx, ContextCallback callback) {
        timetableRepository.getSlots(new DataCallback<List<TimetableSlot>>() {
            @Override
            public void onSuccess(List<TimetableSlot> slots) {
                if (slots != null) ctx.slots = slots;
                callback.onReady(ctx);
            }

            @Override
            public void onError(Exception e) {
                callback.onReady(ctx);
            }
        });
    }

    /** Step 2: fill the destination / start from the timetable and profile. */
    private void resolve(TripQuery query, Context ctx, boolean understoodByAi,
                         boolean pickedByHand, long start) {
        lastQuery = query;
        AssistantResult result = new AssistantResult();
        result.query = query;
        result.understoodByAi = understoodByAi;
        result.pickedByHand = pickedByHand;

        // "When should I leave for my next class?"
        if (query.nextClass) {
            TimetableSlot next = TimetableRepository.pickNextClass(ctx.slots, ctx.now);
            if (next == null && query.toPlaceId == null) {
                result.kind = AssistantResult.Kind.NO_CLASS;
                finish(result, start);
                return;
            }
            if (query.toPlaceId == null && TimetableSlot.isOnline(next)) {
                result.kind = AssistantResult.Kind.ONLINE_CLASS;
                result.nextClass = next;
                result.classStart = ClassTrip.parse(next.startTime);
                finish(result, start);
                return;
            }
            if (next != null && (query.toPlaceId == null || query.toPlaceId.equals(next.placeId))) {
                query.toPlaceId = next.placeId;
                result.nextClass = next;
                result.classStart = ClassTrip.parse(next.startTime);
            }
        }

        // No start given: where is the student now?
        if (query.fromPlaceId == null && !pickedByHand) {
            List<Place> placeList = places.getValue();
            ClassTrip.Start guess = ClassTrip.guessStart(
                    TimetableRepository.scheduleFor(ctx.slots, ctx.now.toLocalDate()),
                    ctx.now.toLocalTime(),
                    ctx.profile != null ? ctx.profile.residentialCollege : null,
                    new PlaceMatcher(placeList != null ? placeList : Collections.emptyList()));
            if (guess != null && !guess.placeId.equals(query.toPlaceId)) {
                query.fromPlaceId = guess.placeId;
                result.startReason = guess.reason;
                result.startCourse = guess.courseCode;
            }
        }

        result.fromName = placeName(query.fromPlaceId);
        result.toName = placeName(query.toPlaceId);

        if (!query.isComplete()) {
            result.kind = AssistantResult.Kind.NEED_PLACES;
            finish(result, start);
            return;
        }

        routeRepository.getRoutesBetween(query.fromPlaceId, query.toPlaceId, new DataCallback<List<Route>>() {
            @Override
            public void onSuccess(List<Route> routes) {
                if (routes == null || routes.isEmpty()) {
                    result.kind = AssistantResult.Kind.NO_ROUTE;
                    finish(result, start);
                    return;
                }
                loadWeather(routes, result, ctx, start);
            }

            @Override
            public void onError(Exception e) {
                state.setValue(Resource.error("Couldn't load routes: " + e.getMessage()));
            }
        });
    }

    /** Weather and reports are optional too. */
    private void loadWeather(List<Route> routes, AssistantResult result, Context ctx, long start) {
        weatherRepository.getWeather(new DataCallback<Weather>() {
            @Override
            public void onSuccess(Weather weather) {
                loadReports(routes, weather, result, ctx, start);
            }

            @Override
            public void onError(Exception e) {
                loadReports(routes, simulatedWeatherOrNull(), result, ctx, start);
            }
        });
    }

    private void loadReports(List<Route> routes, @Nullable Weather weather,
                             AssistantResult result, Context ctx, long start) {
        reportRepository.getActiveReports(new DataCallback<List<HazardReport>>() {
            @Override
            public void onSuccess(List<HazardReport> reports) {
                choose(routes, weather, reports, result, ctx, start);
            }

            @Override
            public void onError(Exception e) {
                choose(routes, weather, Collections.emptyList(), result, ctx, start);
            }
        });
    }

    private void choose(List<Route> routes, @Nullable Weather weather, List<HazardReport> reports,
                        AssistantResult result, Context ctx, long start) {
        TripQuery query = result.query;

        // What the student asked for now adds to their saved preferences.
        UserProfile.Preferences prefs = new UserProfile.Preferences();
        UserProfile.Preferences saved = ctx.profile != null ? ctx.profile.preferences : null;
        if (saved != null) {
            prefs.avoidRain = saved.avoidRain;
            prefs.avoidHeat = saved.avoidHeat;
            prefs.avoidStairs = saved.avoidStairs;
        }
        prefs.avoidRain |= query.avoidRain;
        prefs.avoidHeat |= query.avoidHeat;

        Route route = planner.choose(routes, weather != null ? weather : new Weather(),
                reports, prefs, query.maxMinutes);
        result.weather = weather;
        if (route == null) {
            result.kind = whyNoRoute(planner, routes, reports);
            finish(result, start);
            return;
        }
        result.kind = AssistantResult.Kind.ROUTE;
        result.route = route;

        if (result.classStart != null) {
            boolean badWeather = weather != null && weather.isBadForWalking();
            result.leaveBy = ClassTrip.leaveBy(result.classStart, route.minutes, badWeather);
            result.late = result.leaveBy.isBefore(ctx.now.toLocalTime());
        }

        if (!result.understoodByAi) {
            // The AI already failed for this question (or wasn't used): don't wait for it again.
            result.explanation = templateExplanation(result);
            finish(result, start);
            return;
        }
        repository.explain(route, weather, query, lastQuestion, result.fromName, result.toName,
                extraFacts(result), new DataCallback<String>() {
                    @Override
                    public void onSuccess(String text) {
                        result.explanation = text;
                        result.explainedByAi = true;
                        finish(result, start);
                    }

                    @Override
                    public void onError(Exception e) {
                        result.explanation = templateExplanation(result);
                        finish(result, start);
                    }
                });
    }

    /** Why the planner found nothing in {@code routes}: would one do without the time limit? */
    static AssistantResult.Kind whyNoRoute(RoutePlanner planner, List<Route> routes,
                                           List<HazardReport> reports) {
        return planner.choose(routes, null, reports, null, null) == null
                ? AssistantResult.Kind.ALL_REPORTED : AssistantResult.Kind.TOO_LONG;
    }

    /** Facts about the class and the start place, for the AI prompt. */
    @Nullable
    static String extraFacts(AssistantResult result) {
        StringBuilder sb = new StringBuilder();
        if (result.nextClass != null && result.classStart != null) {
            sb.append("- Next class: ").append(courseOf(result.nextClass))
              .append(" at ").append(CLOCK.format(result.classStart)).append('\n');
        }
        if (result.leaveBy != null) {
            sb.append("- Leave by: ").append(CLOCK.format(result.leaveBy))
              .append(" (walking time plus a few minutes to spare)\n");
            if (result.late) {
                sb.append("- That time has already passed: tell the student to leave now.\n");
            }
        }
        if (result.startReason == ClassTrip.StartReason.CURRENT_CLASS) {
            sb.append("- Starting point: where their ")
              .append(result.startCourse != null ? result.startCourse + " " : "")
              .append("class is (").append(result.fromName).append(")\n");
        } else if (result.startReason == ClassTrip.StartReason.COLLEGE) {
            sb.append("- Starting point: their residential college (").append(result.fromName).append(")\n");
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    /** RouteExplainer's text, with the leave-by time first when there is a class. */
    static String templateExplanation(AssistantResult result) {
        String base = RouteExplainer.explain(result.route, result.weather, result.query);
        if (result.leaveBy == null || result.classStart == null) return base;
        String lead = result.late
                ? "Leave now: your " + courseOf(result.nextClass) + " class starts at "
                    + CLOCK.format(result.classStart) + ". "
                : "Leave by " + CLOCK.format(result.leaveBy) + " for your " + courseOf(result.nextClass)
                    + " class at " + CLOCK.format(result.classStart) + ". ";
        return lead + base;
    }

    static String courseOf(@Nullable TimetableSlot slot) {
        return slot != null && slot.courseCode != null && !slot.courseCode.trim().isEmpty()
                ? slot.courseCode.trim() : "next";
    }

    private void finish(AssistantResult result, long start) {
        result.responseMs = SystemClock.elapsedRealtime() - start;
        state.setValue(Resource.success(result));
        saveEntry(result);
    }

    /** Saved for the AI evaluation (accuracy and response time). Failures are ignored. */
    private void saveEntry(AssistantResult result) {
        AssistantEntry entry = new AssistantEntry();
        entry.question = lastQuestion;
        entry.fromPlaceId = result.query.fromPlaceId;
        entry.toPlaceId = result.query.toPlaceId;
        entry.routeId = result.route != null ? result.route.id : null;
        entry.answer = result.kind == AssistantResult.Kind.ROUTE ? result.explanation : result.kind.name();
        entry.source = result.understoodByAi && (result.route == null || result.explainedByAi)
                ? "AI" : "FALLBACK";
        entry.responseMs = result.responseMs;
        repository.saveEntry(entry, new DataCallback<Void>() {
            @Override public void onSuccess(Void unused) { }
            @Override public void onError(Exception e) { }
        });
    }

    private void withPlaces(DataCallback<List<Place>> callback) {
        List<Place> cached = places.getValue();
        if (cached != null && !cached.isEmpty()) {
            callback.onSuccess(cached);
            return;
        }
        placeRepository.getPlaces(new DataCallback<List<Place>>() {
            @Override
            public void onSuccess(List<Place> data) {
                if (data == null || data.isEmpty()) {
                    callback.onError(new IllegalStateException("no places in the database yet"));
                    return;
                }
                places.setValue(new ArrayList<>(data));
                callback.onSuccess(data);
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }

    private String placeName(@Nullable String placeId) {
        if (placeId == null) return "";
        List<Place> list = places.getValue();
        if (list != null) {
            for (Place place : list) {
                if (placeId.equals(place.id)) return place.name != null ? place.name : placeId;
            }
        }
        return placeId;
    }

    /** The "Simulate rain" demo switch (Member 4) still works if the weather call fails. */
    @Nullable
    private static Weather simulatedWeatherOrNull() {
        if (!WeatherRepository.simulateRain) return null;
        Weather weather = new Weather();
        weather.now = Weather.Condition.RAIN;
        weather.nextHour = Weather.Condition.RAIN;
        weather.rainProbabilityNextHour = 90;
        return weather;
    }
}
