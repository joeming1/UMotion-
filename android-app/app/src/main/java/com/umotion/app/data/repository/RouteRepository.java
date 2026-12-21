package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.model.Route;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Owner: Member 3. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class RouteRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();
    private List<Route> cachedRoutes;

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

        if (cachedRoutes != null) {
            callback.onSuccess(filterAndSortRoutes(cachedRoutes, idA, idB));
            return;
        }

        db.collection(FirestorePaths.ROUTES)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Route> allRoutes = new ArrayList<>();
                    for (Route route : snapshot.toObjects(Route.class)) {
                        if (route == null) {
                            continue;
                        }
                        if (route.steps == null) {
                            route.steps = new ArrayList<>();
                        }
                        allRoutes.add(route);
                    }
                    if (!allRoutes.isEmpty()) {
                        cachedRoutes = new ArrayList<>(allRoutes);
                    }
                    callback.onSuccess(filterAndSortRoutes(allRoutes, idA, idB));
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

        if (cachedRoutes != null) {
            for (Route route : cachedRoutes) {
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
                    if (route.steps == null) {
                        route.steps = new ArrayList<>();
                    }
                    callback.onSuccess(route);
                })
                .addOnFailureListener(callback::onError);
    }

    private static List<Route> filterAndSortRoutes(List<Route> routes, String idA, String idB) {
        List<Route> matching = new ArrayList<>();
        for (Route route : routes) {
            if (route.connects(idA, idB)) {
                matching.add(route);
            }
        }
        matching.sort(Comparator.comparingLong((Route r) -> r.minutes)
                .thenComparing(r -> r.id == null ? "" : r.id));
        return matching;
    }
}
