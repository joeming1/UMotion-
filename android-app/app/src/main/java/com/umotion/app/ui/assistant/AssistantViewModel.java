package com.umotion.app.ui.assistant;

import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.assistant.PlaceMatcher;
import com.umotion.app.data.assistant.RouteExplainer;
import com.umotion.app.data.assistant.TripQueryValidator;
import com.umotion.app.data.model.AssistantEntry;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TripQuery;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;
import com.umotion.app.data.repository.AssistantRepository;
import com.umotion.app.data.repository.PlaceRepository;
import com.umotion.app.data.repository.ReportRepository;
import com.umotion.app.data.repository.RoutePlanner;
import com.umotion.app.data.repository.RouteRepository;
import com.umotion.app.data.repository.UserRepository;
import com.umotion.app.data.repository.WeatherRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * FR-13 to FR-15. Owner: Member 5. Holds UI state for AssistantFragment; talks only to repositories.
 *
 * Flow for one question:
 *  1. AI turns the question into a TripQuery (place ids checked against the seeded places).
 *     If the AI fails, PlaceMatcher matches place names without AI.
 *  2. Start or destination still unknown → NEED_PLACES: the screen shows the manual picker.
 *  3. Load routes, weather, active reports and the user's preferences, and let RoutePlanner
 *     (Member 3) choose. The AI never chooses or invents a route.
 *  4. AI explains the chosen route; if it fails, RouteExplainer's template is used.
 *  5. Save the question and result to users/{uid}/assistantHistory for the AI evaluation.
 */
public class AssistantViewModel extends ViewModel {

    private final AssistantRepository repository = new AssistantRepository();
    private final PlaceRepository placeRepository = new PlaceRepository();
    private final RouteRepository routeRepository = new RouteRepository();
    private final WeatherRepository weatherRepository = new WeatherRepository();
    private final ReportRepository reportRepository = new ReportRepository();
    private final UserRepository userRepository = new UserRepository();
    private final RoutePlanner planner = new RoutePlanner();

    private final MutableLiveData<Resource<AssistantResult>> state = new MutableLiveData<>();
    private final MutableLiveData<List<Place>> places = new MutableLiveData<>();

    /** The last question, so a manual place pick keeps its time limit and rain / heat wishes. */
    @Nullable private String lastQuestion;
    @Nullable private TripQuery lastQuery;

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

    /** FR-13: the student typed a question. */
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
                        handleQuery(TripQueryValidator.merge(fromAi, local), true, false, start);
                    }

                    @Override
                    public void onError(Exception e) {
                        // FR-15: AI unavailable (offline, App Check, quota, timeout).
                        handleQuery(local, false, false, start);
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
        }
        state.setValue(Resource.loading());
        handleQuery(query, false, true, SystemClock.elapsedRealtime());
    }

    // ---------------------------------------------------------------------------------------

    private void handleQuery(TripQuery query, boolean understoodByAi, boolean pickedByHand, long start) {
        lastQuery = query;
        AssistantResult result = new AssistantResult();
        result.query = query;
        result.understoodByAi = understoodByAi;
        result.pickedByHand = pickedByHand;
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
                if (routes.isEmpty()) {
                    result.kind = AssistantResult.Kind.NO_ROUTE;
                    finish(result, start);
                    return;
                }
                loadConditionsAndChoose(routes, result, start);
            }

            @Override
            public void onError(Exception e) {
                state.setValue(Resource.error("Couldn't load routes: " + e.getMessage()));
            }
        });
    }

    /** Weather, reports and preferences are optional: if one fails, carry on without it. */
    private void loadConditionsAndChoose(List<Route> routes, AssistantResult result, long start) {
        weatherRepository.getWeather(new DataCallback<Weather>() {
            @Override
            public void onSuccess(Weather weather) {
                loadReports(routes, weather, result, start);
            }

            @Override
            public void onError(Exception e) {
                loadReports(routes, simulatedWeatherOrNull(), result, start);
            }
        });
    }

    private void loadReports(List<Route> routes, @Nullable Weather weather,
                             AssistantResult result, long start) {
        reportRepository.getActiveReports(new DataCallback<List<HazardReport>>() {
            @Override
            public void onSuccess(List<HazardReport> reports) {
                loadPreferences(routes, weather, reports, result, start);
            }

            @Override
            public void onError(Exception e) {
                loadPreferences(routes, weather, Collections.emptyList(), result, start);
            }
        });
    }

    private void loadPreferences(List<Route> routes, @Nullable Weather weather,
                                 List<HazardReport> reports, AssistantResult result, long start) {
        userRepository.getProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                choose(routes, weather, reports, profile.preferences, result, start);
            }

            @Override
            public void onError(Exception e) {
                choose(routes, weather, reports, null, result, start);
            }
        });
    }

    private void choose(List<Route> routes, @Nullable Weather weather, List<HazardReport> reports,
                        @Nullable UserProfile.Preferences saved, AssistantResult result, long start) {
        TripQuery query = result.query;

        // What the student asked for now adds to their saved preferences.
        UserProfile.Preferences prefs = new UserProfile.Preferences();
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
            result.kind = AssistantResult.Kind.NO_ROUTE;
            finish(result, start);
            return;
        }
        result.kind = AssistantResult.Kind.ROUTE;
        result.route = route;

        if (!result.understoodByAi) {
            // The AI already failed for this question (or wasn't used): don't wait for it again.
            result.explanation = RouteExplainer.explain(route, weather, query);
            finish(result, start);
            return;
        }
        repository.explain(route, weather, query, lastQuestion, result.fromName, result.toName,
                new DataCallback<String>() {
                    @Override
                    public void onSuccess(String text) {
                        result.explanation = text;
                        result.explainedByAi = true;
                        finish(result, start);
                    }

                    @Override
                    public void onError(Exception e) {
                        result.explanation = RouteExplainer.explain(route, weather, query);
                        finish(result, start);
                    }
                });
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

    /** The "Simulate rain" demo switch (Member 4) still works before the weather API is done. */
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
