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
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;
import com.umotion.app.data.repository.PlaceRepository;
import com.umotion.app.data.repository.ReportRepository;
import com.umotion.app.data.repository.RoutePlanner;
import com.umotion.app.data.repository.RouteRepository;
import com.umotion.app.data.repository.UserRepository;
import com.umotion.app.data.repository.WeatherRepository;

import java.util.ArrayList;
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
    private final RoutePlanner routePlanner = new RoutePlanner();

    private final MutableLiveData<Resource<List<Place>>> places = new MutableLiveData<>();
    private final MutableLiveData<Resource<RoutePlanResult>> planResult = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Place> selectedOrigin = new MutableLiveData<>();
    private final MutableLiveData<Place> selectedDestination = new MutableLiveData<>();

    public LiveData<Resource<List<Place>>> getPlaces() {
        return places;
    }

    public LiveData<Resource<RoutePlanResult>> getPlanResult() {
        return planResult;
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
            }

            @Override
            public void onError(Exception e) {
                placesLoadState.onError(e);
                isLoading.setValue(placesLoadState.isLoading);
                places.setValue(placesLoadState.resource);
            }
        });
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

    /** FR-07: case-insensitive filter matching place name or any alias. */
    public static List<Place> filterPlaces(@Nullable List<Place> allPlaces, @Nullable String query) {
        if (allPlaces == null || allPlaces.isEmpty()) {
            return Collections.emptyList();
        }
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return new ArrayList<>(allPlaces);
        }
        List<Place> matches = new ArrayList<>();
        for (Place place : allPlaces) {
            if (place == null) {
                continue;
            }
            if (place.name != null && place.name.toLowerCase(Locale.ROOT).contains(normalized)) {
                matches.add(place);
                continue;
            }
            if (place.aliases != null) {
                for (String alias : place.aliases) {
                    if (alias != null && alias.toLowerCase(Locale.ROOT).contains(normalized)) {
                        matches.add(place);
                        break;
                    }
                }
            }
        }
        return matches;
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
