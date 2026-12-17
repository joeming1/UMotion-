package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.Route;

import java.util.List;

/**
 * Owner: Member 3. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class RouteRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-08: all routes between two places, in either direction. Used by Members 2, 4 and 5. */
    public void getRoutesBetween(String placeIdA, String placeIdB, DataCallback<List<Route>> callback) {
        callback.onError(notImplemented()); // TODO (Member 3)
    }

    /** One route by id (for reports and trip history). */
    public void getRoute(String routeId, DataCallback<Route> callback) {
        callback.onError(notImplemented()); // TODO (Member 3)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
