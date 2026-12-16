package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.FreeSlot;
import com.umotion.app.data.model.Recommendation;

import java.util.List;

/**
 * Owner: Member 5. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class RecommendationRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    // TODO (Member 5): create the Gemini model with Firebase AI Logic, e.g.
    //  GenerativeModel ai = FirebaseAI.getInstance(GenerativeBackend.googleAI())
    //          .generativeModel("<model name>", <GenerationConfig with responseSchema>);
    //  GenerativeModelFutures model = GenerativeModelFutures.from(ai);
    //  See https://firebase.google.com/docs/ai-logic/get-started?platform=android

    /** FR-13 / FR-15: up to 3 validated suggestions for the slot (AI, or RULE fallback). */
    public void getRecommendations(FreeSlot slot, DataCallback<List<Recommendation>> callback) {
        callback.onError(notImplemented()); // TODO (Member 5)
    }

    /** FR-14: feedback = UP / DOWN; status = DONE / SKIPPED. */
    public void sendFeedback(String recommendationId, String status, String feedback,
                             DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 5)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
