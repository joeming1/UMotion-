package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.model.Place;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Owner: Member 3. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class PlaceRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();
    private List<Place> cachedPlaces;

    /** FR-07: all campus places (seeded). Used by every module that shows a place picker. */
    public void getPlaces(DataCallback<List<Place>> callback) {
        if (callback == null) {
            return;
        }
        if (!auth.isSignedIn()) {
            callback.onError(new IllegalStateException("User must be signed in to load places."));
            return;
        }
        if (cachedPlaces != null) {
            callback.onSuccess(new ArrayList<>(cachedPlaces));
            return;
        }

        db.collection(FirestorePaths.PLACES)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Place> places = new ArrayList<>();
                    for (Place place : snapshot.toObjects(Place.class)) {
                        if (place == null) {
                            continue;
                        }
                        if (place.aliases == null) {
                            place.aliases = new ArrayList<>();
                        }
                        places.add(place);
                    }
                    places.sort(Comparator.comparing(
                            p -> p.name == null ? "" : p.name,
                            String.CASE_INSENSITIVE_ORDER));
                    if (!places.isEmpty()) {
                        cachedPlaces = new ArrayList<>(places);
                    }
                    callback.onSuccess(places);
                })
                .addOnFailureListener(callback::onError);
    }
}
