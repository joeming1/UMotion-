package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.AssistantEntry;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TripQuery;
import com.umotion.app.data.model.Weather;

import java.util.List;

/**
 * Owner: Member 5. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class AssistantRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    // TODO (Member 5): create the Gemini model with Firebase AI Logic, e.g.
    //  GenerativeModel ai = FirebaseAI.getInstance(GenerativeBackend.googleAI())
    //          .generativeModel("<model name>", <GenerationConfig with responseSchema>);
    //  GenerativeModelFutures model = GenerativeModelFutures.from(ai);
    //  See https://firebase.google.com/docs/ai-logic/get-started?platform=android
    //
    // Rule: the AI never invents routes. It only (1) understands the question and
    // (2) explains a route that RoutePlanner already chose.

    /**
     * FR-13: turn a free-text question into a TripQuery.
     * The AI may only answer with place ids from {@code places} (send names + aliases in the prompt).
     */
    public void understand(String question, List<Place> places, DataCallback<TripQuery> callback) {
        callback.onError(notImplemented()); // TODO (Member 5)
    }

    /** FR-14: a short explanation of why this route was chosen, given the weather. */
    public void explain(Route route, Weather weather, TripQuery query, DataCallback<String> callback) {
        callback.onError(notImplemented()); // TODO (Member 5)
    }

    /** FR-15: save the question and result to users/{uid}/assistantHistory (for evaluation). */
    public void saveEntry(AssistantEntry entry, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 5)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
