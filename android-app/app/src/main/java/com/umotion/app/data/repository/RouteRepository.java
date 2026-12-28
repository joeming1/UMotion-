package com.umotion.app.data.repository;

import com.google.firebase.firestore.Filter;
import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.model.Route;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Owner: Member 3. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class RouteRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();
    /** Routes already read, by pair of place ids. */
    private final Map<String, List<Route>> cachedRoutes = new HashMap<>();

    /** FR-08: all routes between two places, in either direction. Used by Members 2, 4 and 5. */
    public void getRoutesBetween(String placeIdA, String placeIdB, DataCallback<List<Route>> callback) {
        if (callback == null) {
            return;
        }
        if (!auth.isSignedIn()) {
            callback.onError(new IllegalStateException("User must be signed in to load routes."));
            return;
        }
        if (placeIdA == null || placeIdA.trim().isEmpty()
                || placeIdB == null || placeIdB.trim().isEmpty()) {
            callback.onError(new IllegalArgumentException("Both place IDs must be provided."));
            return;
        }
        String idA = placeIdA.trim();
        String idB = placeIdB.trim();
        if (idA.equals(idB)) {
            callback.onSuccess(new ArrayList<>());
            return;
        }

        String pair = idA.compareTo(idB) < 0 ? idA + "|" + idB : idB + "|" + idA;
        List<Route> cached = cachedRoutes.get(pair);
        if (cached != null) {
            callback.onSuccess(sortRoutes(cached, idA));
            return;
        }

        // Only this pair: there are over 1,000 routes, and Firestore counts every document read.
        db.collection(FirestorePaths.ROUTES)
                .where(Filter.or(
                        Filter.and(Filter.equalTo("fromPlaceId", idA), Filter.equalTo("toPlaceId", idB)),
                        Filter.and(Filter.equalTo("fromPlaceId", idB), Filter.equalTo("toPlaceId", idA))))
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Route> routes = new ArrayList<>();
                    for (Route route : snapshot.toObjects(Route.class)) {
                        if (route != null) {
                            routes.add(withSteps(route));
                        }
                    }
                    if (!routes.isEmpty()) {
                        cachedRoutes.put(pair, routes);
                    }
                    callback.onSuccess(sortRoutes(routes, idA));
                })
                .addOnFailureListener(callback::onError);
    }

    /** One route by id (for reports and trip history). */
    public void getRoute(String routeId, DataCallback<Route> callback) {
        if (callback == null) {
            return;
        }
        if (!auth.isSignedIn()) {
            callback.onError(new IllegalStateException("User must be signed in to load routes."));
            return;
        }
        if (routeId == null || routeId.trim().isEmpty()) {
            callback.onError(new IllegalArgumentException("Route ID must not be empty."));
            return;
        }
        String normalizedId = routeId.trim();

        for (List<Route> routes : cachedRoutes.values()) {
            for (Route route : routes) {
                if (normalizedId.equals(route.id)) {
                    callback.onSuccess(route);
                    return;
                }
            }
        }

        db.collection(FirestorePaths.ROUTES)
                .document(normalizedId)
                .get()
                .addOnSuccessListener(doc -> {
                    Route route = doc.exists() ? doc.toObject(Route.class) : null;
                    if (route == null) {
                        callback.onError(new IllegalArgumentException("Route not found: " + normalizedId));
                        return;
                    }
                    callback.onSuccess(withSteps(route));
                })
                .addOnFailureListener(callback::onError);
    }

    /** Quickest first, with the steps in the direction the user walks. */
    private static List<Route> sortRoutes(List<Route> routes, String startPlaceId) {
        List<Route> sorted = new ArrayList<>();
        for (Route route : routes) {
            sorted.add(route.startingFrom(startPlaceId));
        }
        sorted.sort(Comparator.comparingLong((Route r) -> r.minutes)
                .thenComparing(r -> r.id == null ? "" : r.id));
        return sorted;
    }

    private static Route withSteps(Route route) {
        if (route.steps == null) {
            route.steps = new ArrayList<>();
        }
        if (route.stepsBack == null) {
            route.stepsBack = new ArrayList<>();
        }
        return route;
    }
}
