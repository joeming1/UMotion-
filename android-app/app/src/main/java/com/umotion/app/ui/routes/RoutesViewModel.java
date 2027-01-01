package com.umotion.app.ui.routes;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.Trip;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;
import com.umotion.app.data.repository.PlaceRepository;
import com.umotion.app.data.repository.ReportRepository;
import com.umotion.app.data.repository.RoutePlanner;
import com.umotion.app.data.repository.RouteRepository;
import com.umotion.app.data.repository.TripRepository;
import com.umotion.app.data.repository.UserRepository;
import com.umotion.app.data.repository.WeatherRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Owner: Member 3. Holds UI state for RoutesFragment; talks only to repositories and RoutePlanner.
 */
public class RoutesViewModel extends ViewModel {

    /** Combined result for FR-08 & FR-09 route display. */
    public static class RoutePlanResult {
        public final List<Route> routes;
        @Nullable public final Route recommended;
        public final Weather weather;
        public final List<HazardReport> activeReports;
        public final UserProfile.Preferences preferences;

        public RoutePlanResult(List<Route> routes,
                               @Nullable Route recommended,
                               Weather weather,
                               List<HazardReport> activeReports,
                               UserProfile.Preferences preferences) {
            this.routes = routes;
            this.recommended = recommended;
            this.weather = weather;
            this.activeReports = activeReports;
            this.preferences = preferences;
        }
    }

    private final PlaceRepository placeRepository = new PlaceRepository();
    private final RouteRepository routeRepository = new RouteRepository();
    private final WeatherRepository weatherRepository = new WeatherRepository();
    private final ReportRepository reportRepository = new ReportRepository();
    private final UserRepository userRepository = new UserRepository();
    private final TripRepository tripRepository = new TripRepository();
    private final RoutePlanner routePlanner = new RoutePlanner();

    private final MutableLiveData<Resource<List<Place>>> places = new MutableLiveData<>();
    private final MutableLiveData<Resource<RoutePlanResult>> planResult = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> walkSave = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Place> selectedOrigin = new MutableLiveData<>();
    private final MutableLiveData<Place> selectedDestination = new MutableLiveData<>();

    /** Places from "Plan trip", until the campus places are loaded and they can be filled in. */
    @Nullable private String tripFromId;
    @Nullable private String tripToId;
    private boolean tripStarted;
    /** Time limit of the routes on screen. */
    @Nullable private Integer plannedMaxMinutes;

    public LiveData<Resource<List<Place>>> getPlaces() {
        return places;
    }

    public LiveData<Resource<RoutePlanResult>> getPlanResult() {
        return planResult;
    }

    /** FR-18: saving "I walked this route". Null = not saved yet for the routes on screen. */
    public LiveData<Resource<Void>> getWalkSave() {
        return walkSave;
    }

    /** FR-18: saves a walk for My impact. At most one for each search, so a double tap counts once. */
    public void saveWalk(Route route, String replacedMode) {
        Resource<Void> current = walkSave.getValue();
        Resource<RoutePlanResult> shown = planResult.getValue();
        if (current != null || shown == null || shown.data == null) {
            return;
        }
        Resource<Void> saving = Resource.loading();
        walkSave.setValue(saving);
        tripRepository.logTrip(walkOf(route, shown.data.weather, replacedMode), new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                finish(Resource.success(null));
            }

            @Override
            public void onError(Exception e) {
                finish(Resource.error(e == null ? null : e.getMessage()));
            }

            /** Ignored if the user has searched again since: the new routes have not been walked. */
            private void finish(Resource<Void> result) {
                if (walkSave.getValue() == saving) {
                    walkSave.setValue(result);
                }
            }
        });
    }

    /** Call after showing that a walk couldn't be saved, so the user can try again. */
    public void walkErrorShown() {
        walkSave.setValue(null);
    }

    /** The trip to save. {@code replacedMode}: GRAB / CAR / BUS / WALK_ANYWAY. */
    static Trip walkOf(Route route, Weather weather, String replacedMode) {
        Trip trip = new Trip();
        trip.routeId = route.id;
        trip.fromPlaceId = route.fromPlaceId;
        trip.toPlaceId = route.toPlaceId;
        trip.distanceKm = route.distanceKm;
        trip.coveredPercent = route.coveredPercent;
        trip.weather = weather.now.name();
        trip.replacedMode = replacedMode;
        return trip;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<Place> getSelectedOrigin() {
        return selectedOrigin;
    }

    public LiveData<Place> getSelectedDestination() {
        return selectedDestination;
    }

    /** Pure Java state tracker so loading-state resets can be unit-tested without Android Looper. */
    static final class PlacesLoadState {
        boolean isLoading;
        Resource<List<Place>> resource;

        void onStart() {
            isLoading = true;
            resource = Resource.loading();
        }

        void onSuccess(@Nullable List<Place> data) {
            isLoading = false;
            resource = Resource.success(data != null ? data : Collections.emptyList());
        }

        void onError(@Nullable Exception e) {
            isLoading = false;
            String msg = e != null && e.getMessage() != null && !e.getMessage().trim().isEmpty()
                    ? e.getMessage()
                    : "Could not load places.";
            resource = Resource.error(msg);
        }
    }

    private final PlacesLoadState placesLoadState = new PlacesLoadState();

    public void loadPlaces() {
        placesLoadState.onStart();
        isLoading.setValue(placesLoadState.isLoading);
        places.setValue(placesLoadState.resource);

        placeRepository.getPlaces(new DataCallback<List<Place>>() {
            @Override
            public void onSuccess(List<Place> data) {
                placesLoadState.onSuccess(data);
                isLoading.setValue(placesLoadState.isLoading);
                places.setValue(placesLoadState.resource);
                fillInTrip(placesLoadState.resource.data);
            }

            @Override
            public void onError(Exception e) {
                placesLoadState.onError(e);
                isLoading.setValue(placesLoadState.isLoading);
                places.setValue(placesLoadState.resource);
            }
        });
    }

    /**
     * FR-06: fills in From and To once the places are loaded. Either id can be null: that box is
     * left for the user. Only the first call counts, so a rotation keeps what the user changed.
     */
    public void startTrip(@Nullable String fromPlaceId, @Nullable String toPlaceId) {
        if (tripStarted) {
            return;
        }
        tripStarted = true;
        tripFromId = fromPlaceId;
        tripToId = toPlaceId;
    }

    private void fillInTrip(List<Place> loaded) {
        Place from = placeWithId(loaded, tripFromId);
        Place to = placeWithId(loaded, tripToId);
        if (from != null) {
            tripFromId = null;
            selectedOrigin.setValue(from);
        }
        if (to != null) {
            tripToId = null;
            selectedDestination.setValue(to);
        }
    }

    /** Null if there is no id, or no place with it. */
    @Nullable
    public static Place placeWithId(@Nullable List<Place> places, @Nullable String id) {
        if (places != null && id != null) {
            for (Place place : places) {
                if (place != null && id.equals(place.id)) {
                    return place;
                }
            }
        }
        return null;
    }

    public void setOrigin(@Nullable Place place) {
        selectedOrigin.setValue(place);
    }

    public void setDestination(@Nullable Place place) {
        selectedDestination.setValue(place);
    }

    public void swapPlaces() {
        Place origin = selectedOrigin.getValue();
        Place destination = selectedDestination.getValue();
        selectedOrigin.setValue(destination);
        selectedDestination.setValue(origin);
    }

    /**
     * FR-07: places whose name or an alias contains {@code query}, ignoring case. Best match first:
     * the same text, then names that start with it, then the rest ("kk1" gives KK1 before KK10).
     */
    public static List<Place> filterPlaces(@Nullable List<Place> allPlaces, @Nullable String query) {
        if (allPlaces == null || allPlaces.isEmpty()) {
            return Collections.emptyList();
        }
        String normalized = normalize(query);
        if (normalized.isEmpty()) {
            return new ArrayList<>(allPlaces);
        }
        List<List<Place>> byRank = Arrays.asList(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (Place place : allPlaces) {
            int rank = place == null ? NO_MATCH : rank(place, normalized);
            if (rank != NO_MATCH) {
                byRank.get(rank).add(place);
            }
        }
        List<Place> matches = new ArrayList<>();
        for (List<Place> places : byRank) {
            matches.addAll(places);
        }
        return matches;
    }

    /**
     * The place meant by typed text, without picking it from the list: the one with exactly this
     * name or alias, or the only one that contains it. Null if there is none, or more than one.
     */
    @Nullable
    public static Place matchPlace(@Nullable List<Place> allPlaces, @Nullable String typed) {
        String normalized = normalize(typed);
        if (normalized.isEmpty()) {
            return null;
        }
        List<Place> matches = filterPlaces(allPlaces, typed);
        if (matches.size() == 1) {
            return matches.get(0);
        }
        boolean oneExact = matches.size() > 1 && rank(matches.get(0), normalized) == 0
                && rank(matches.get(1), normalized) != 0;
        return oneExact ? matches.get(0) : null;
    }

    /** What the From and To boxes show for a place. */
    public static String displayName(@Nullable Place place) {
        if (place == null) {
            return "";
        }
        return place.name != null ? place.name : place.id != null ? place.id : "";
    }

    private static final int NO_MATCH = 3;

    /** 0 = same text, 1 = starts with it, 2 = contains it, {@link #NO_MATCH}. */
    private static int rank(Place place, String normalizedQuery) {
        int best = rank(place.name, normalizedQuery);
        if (place.aliases != null) {
            for (String alias : place.aliases) {
                best = Math.min(best, rank(alias, normalizedQuery));
            }
        }
        return best;
    }

    private static int rank(@Nullable String text, String normalizedQuery) {
        String normalized = normalize(text);
        if (normalized.equals(normalizedQuery)) {
            return 0;
        }
        if (normalized.startsWith(normalizedQuery)) {
            return 1;
        }
        return normalized.contains(normalizedQuery) ? 2 : NO_MATCH;
    }

    private static String normalize(@Nullable String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    /** FR-17: checks the routes on screen against the latest reports. Does nothing if there are none. */
    public void refreshReports() {
        Resource<RoutePlanResult> shown = planResult.getValue();
        if (shown == null || shown.data == null) {
            return;
        }
        RoutePlanResult old = shown.data;
        reportRepository.getActiveReports(new DataCallback<List<HazardReport>>() {
            @Override
            public void onSuccess(List<HazardReport> reports) {
                if (planResult.getValue() != shown || reports == null) {
                    return;   // searched again since
                }
                Route recommended = routePlanner.choose(
                        old.routes, old.weather, reports, old.preferences, plannedMaxMinutes);
                planResult.setValue(Resource.success(new RoutePlanResult(
                        old.routes, recommended, old.weather, reports, old.preferences)));
            }

            @Override
            public void onError(Exception e) {
                // Keep showing the reports we had.
            }
        });
    }

    /** FR-08 & FR-09: loads routes between origin and destination and picks the recommended route. */
    public void planRoutes(@Nullable Integer maxMinutes) {
        Place origin = selectedOrigin.getValue();
        Place destination = selectedDestination.getValue();
        if (origin == null || destination == null || origin.id == null || destination.id == null) {
            isLoading.setValue(false);
            return;
        }
        if (origin.id.equals(destination.id)) {
            isLoading.setValue(false);
            return;
        }

        plannedMaxMinutes = maxMinutes;
        walkSave.setValue(null);   // new routes: a walk can be saved again
        isLoading.setValue(true);
        planResult.setValue(Resource.loading());

        final List<Route>[] routesHolder = new List[1];
        final Weather[] weatherHolder = new Weather[]{new Weather()};
        final List<HazardReport>[] reportsHolder = new List[]{Collections.emptyList()};
        final UserProfile.Preferences[] prefsHolder = new UserProfile.Preferences[]{new UserProfile.Preferences()};
        final String[] routeErrorHolder = new String[1];

        AtomicInteger remaining = new AtomicInteger(4);
        Runnable onSubTaskDone = () -> {
            if (remaining.decrementAndGet() != 0) {
                return;
            }
            isLoading.setValue(false);
            if (routeErrorHolder[0] != null) {
                planResult.setValue(Resource.error(routeErrorHolder[0]));
                return;
            }
            List<Route> routeList = routesHolder[0] != null ? routesHolder[0] : Collections.emptyList();
            Route recommended = routePlanner.choose(
                    routeList,
                    weatherHolder[0],
                    reportsHolder[0],
                    prefsHolder[0],
                    maxMinutes);
            planResult.setValue(Resource.success(new RoutePlanResult(
                    routeList,
                    recommended,
                    weatherHolder[0],
                    reportsHolder[0],
                    prefsHolder[0])));
        };

        routeRepository.getRoutesBetween(origin.id, destination.id, new DataCallback<List<Route>>() {
            @Override
            public void onSuccess(List<Route> data) {
                routesHolder[0] = data;
                onSubTaskDone.run();
            }

            @Override
            public void onError(Exception e) {
                routeErrorHolder[0] = e != null && e.getMessage() != null
                        ? e.getMessage() : "Could not load routes.";
                onSubTaskDone.run();
            }
        });

        weatherRepository.getWeather(new DataCallback<Weather>() {
            @Override
            public void onSuccess(Weather data) {
                if (data != null) {
                    weatherHolder[0] = data;
                }
                onSubTaskDone.run();
            }

            @Override
            public void onError(Exception e) {
                onSubTaskDone.run();
            }
        });

        reportRepository.getActiveReports(new DataCallback<List<HazardReport>>() {
            @Override
            public void onSuccess(List<HazardReport> data) {
                if (data != null) {
                    reportsHolder[0] = data;
                }
                onSubTaskDone.run();
            }

            @Override
            public void onError(Exception e) {
                onSubTaskDone.run();
            }
        });

        userRepository.getProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile data) {
                if (data != null && data.preferences != null) {
                    prefsHolder[0] = data.preferences;
                }
                onSubTaskDone.run();
            }

            @Override
            public void onError(Exception e) {
                onSubTaskDone.run();
            }
        });
    }
}
