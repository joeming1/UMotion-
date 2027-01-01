package com.umotion.app.ui.reports;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umotion.app.data.DataCallback;
import com.umotion.app.data.Resource;
import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.repository.PlaceRepository;
import com.umotion.app.data.repository.ReportRepository;
import com.umotion.app.data.repository.RouteRepository;
import com.umotion.app.ui.routes.RoutesViewModel;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Owner: Member 6. Holds UI state for ReportsFragment; talks only to repositories. */
public class ReportsViewModel extends ViewModel {

    private final ReportRepository repository = new ReportRepository();
    private final PlaceRepository placeRepository = new PlaceRepository();
    private final RouteRepository routeRepository = new RouteRepository();

    private final MutableLiveData<Resource<List<Place>>> places = new MutableLiveData<>();
    private final MutableLiveData<Place> selectedFrom = new MutableLiveData<>();
    private final MutableLiveData<Place> selectedTo = new MutableLiveData<>();
    private final MutableLiveData<Resource<List<Route>>> routes = new MutableLiveData<>();
    @Nullable private Route selectedRoute;
    @Nullable private String selectedType;

    private final MutableLiveData<Resource<List<HazardReport>>> activeReports = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Route>> reportedRoutes = new MutableLiveData<>(new HashMap<>());
    private final MutableLiveData<Resource<String>> submitState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> confirmState = new MutableLiveData<>();

    /** From "Report a problem" on a route, until they can be filled in. */
    private boolean started;
    @Nullable private String startFromId;
    @Nullable private String startToId;
    @Nullable private String startRouteId;

    public LiveData<Resource<List<Place>>> getPlaces() {
        return places;
    }

    public LiveData<Place> getSelectedFrom() {
        return selectedFrom;
    }

    public LiveData<Place> getSelectedTo() {
        return selectedTo;
    }

    /** Routes between the two chosen places. Null until two different places are chosen. */
    public LiveData<Resource<List<Route>>> getRoutes() {
        return routes;
    }

    @Nullable
    public Route getSelectedRoute() {
        return selectedRoute;
    }

    public void setSelectedRoute(@Nullable Route route) {
        selectedRoute = route;
    }

    /** FLOOD / FALLEN_TREE / BLOCKED / SLIPPERY, or null if not chosen yet. */
    @Nullable
    public String getSelectedType() {
        return selectedType;
    }

    public void setSelectedType(@Nullable String type) {
        selectedType = type;
    }

    public LiveData<Resource<List<HazardReport>>> getActiveReports() {
        return activeReports;
    }

    /** Routes of the active reports, by id. The value is null if that route doesn't exist. */
    public LiveData<Map<String, Route>> getReportedRoutes() {
        return reportedRoutes;
    }

    public LiveData<Resource<String>> getSubmitState() {
        return submitState;
    }

    public LiveData<Resource<Void>> getConfirmState() {
        return confirmState;
    }

    /**
     * FR-16: fills in the route the user came from, once the places are loaded. All ids are null
     * when opened from the tab. Only the first call counts, so a rotation keeps the user's changes.
     */
    public void startReport(@Nullable String fromPlaceId, @Nullable String toPlaceId,
                            @Nullable String routeId) {
        if (started) {
            return;
        }
        started = true;
        startFromId = fromPlaceId;
        startToId = toPlaceId;
        startRouteId = routeId;
    }

    public void loadPlaces() {
        places.setValue(Resource.loading());
        placeRepository.getPlaces(new DataCallback<List<Place>>() {
            @Override
            public void onSuccess(List<Place> data) {
                places.setValue(Resource.success(data));
                Place from = RoutesViewModel.placeWithId(data, startFromId);
                Place to = RoutesViewModel.placeWithId(data, startToId);
                if (from != null && to != null) {
                    startFromId = null;
                    startToId = null;
                    selectedFrom.setValue(from);
                    selectedTo.setValue(to);
                    loadRoutes();
                }
            }

            @Override
            public void onError(Exception e) {
                places.setValue(Resource.error(errorMessage(e, "Could not load places.")));
            }
        });
    }

    public void setFrom(@Nullable Place place) {
        selectedFrom.setValue(place);
        loadRoutes();
    }

    public void setTo(@Nullable Place place) {
        selectedTo.setValue(place);
        loadRoutes();
    }

    /** Loads the routes between the two chosen places. */
    public void loadRoutes() {
        selectedRoute = null;
        Place from = selectedFrom.getValue();
        Place to = selectedTo.getValue();
        if (from == null || to == null || from.id == null || from.id.equals(to.id)) {
            routes.setValue(null);
            return;
        }
        Resource<List<Route>> loading = Resource.loading();
        routes.setValue(loading);
        routeRepository.getRoutesBetween(from.id, to.id, new DataCallback<List<Route>>() {
            @Override
            public void onSuccess(List<Route> data) {
                if (routes.getValue() != loading) {
                    return;   // the user has chosen other places since
                }
                selectedRoute = routeToSelect(data, startRouteId);
                startRouteId = null;
                routes.setValue(Resource.success(data));
            }

            @Override
            public void onError(Exception e) {
                if (routes.getValue() == loading) {
                    routes.setValue(Resource.error(errorMessage(e, "Could not load routes.")));
                }
            }
        });
    }

    /** The route with this id, or the only one there is. Null = the user has to choose. */
    @Nullable
    static Route routeToSelect(@Nullable List<Route> routes, @Nullable String routeId) {
        if (routes == null) {
            return null;
        }
        for (Route route : routes) {
            if (routeId != null && routeId.equals(route.id)) {
                return route;
            }
        }
        return routes.size() == 1 ? routes.get(0) : null;
    }

    /** FR-17: fetch all non-expired reports, including cleared ones so a wrong answer can be undone. */
    public void loadActiveReports() {
        activeReports.setValue(Resource.loading());
        repository.getReports(new DataCallback<List<HazardReport>>() {
            @Override
            public void onSuccess(List<HazardReport> data) {
                activeReports.setValue(Resource.success(data));
                loadReportedRoutes(data);
            }

            @Override
            public void onError(Exception e) {
                activeReports.setValue(Resource.error(errorMessage(e, "Failed to load reports.")));
            }
        });
    }

    /** Reports only have a route id, so look up which places each route connects. */
    private void loadReportedRoutes(List<HazardReport> reports) {
        for (String routeId : routeIdsToLoad(reports, reportedRoutes.getValue())) {
            routeRepository.getRoute(routeId, new DataCallback<Route>() {
                @Override
                public void onSuccess(Route route) {
                    addReportedRoute(routeId, route);
                }

                @Override
                public void onError(Exception e) {
                    addReportedRoute(routeId, null);   // tried again at the next refresh
                }
            });
        }
    }

    private void addReportedRoute(String routeId, @Nullable Route route) {
        Map<String, Route> all = new HashMap<>(reportedRoutes.getValue());
        all.put(routeId, route);
        reportedRoutes.setValue(all);
    }

    /**
     * Route ids in the reports that aren't loaded yet, each once. Ids used to be typed by hand, so
     * they can be anything: one with a "/" is not a valid document id and would crash Firestore.
     */
    static Set<String> routeIdsToLoad(List<HazardReport> reports, Map<String, Route> loaded) {
        Set<String> ids = new HashSet<>();
        for (HazardReport report : reports) {
            if (report.routeId != null && !report.routeId.trim().isEmpty()
                    && !report.routeId.contains("/") && loaded.get(report.routeId) == null) {
                ids.add(report.routeId);
            }
        }
        return ids;
    }

    /** FR-16: submit a new hazard report and refresh the active list on success. */
    public void submitReport(HazardReport report) {
        submitState.setValue(Resource.loading());
        repository.report(report, new DataCallback<String>() {
            @Override
            public void onSuccess(String reportId) {
                selectedType = null;
                selectedFrom.setValue(null);
                selectedTo.setValue(null);
                loadRoutes();
                submitState.setValue(Resource.success(reportId));
                loadActiveReports();
            }

            @Override
            public void onError(Exception e) {
                submitState.setValue(Resource.error(errorMessage(e, "Failed to submit report.")));
            }
        });
    }

    /** Call after showing the result, so a rotation doesn't show it (and empty the form) again. */
    public void submitResultShown() {
        submitState.setValue(null);
    }

    /** FR-17: confirm a report as STILL_THERE or CLEARED. */
    public void confirmReport(String reportId, String status) {
        confirmState.setValue(Resource.loading());
        repository.confirm(reportId, status, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                confirmState.setValue(Resource.success(null));
                loadActiveReports();
            }

            @Override
            public void onError(Exception e) {
                confirmState.setValue(Resource.error(errorMessage(e, "Failed to confirm report.")));
            }
        });
    }

    /** Call after showing the result, so a rotation doesn't show it again. */
    public void confirmResultShown() {
        confirmState.setValue(null);
    }

    private String errorMessage(Exception e, String fallback) {
        return (e != null && e.getMessage() != null && !e.getMessage().isEmpty())
                ? e.getMessage()
                : fallback;
    }
}
