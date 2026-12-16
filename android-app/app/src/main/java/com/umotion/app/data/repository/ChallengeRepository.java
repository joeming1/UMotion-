package com.umotion.app.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.model.Challenge;
import com.umotion.app.data.model.ChallengeParticipant;

import java.util.List;

/**
 * Owner: Member 6. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 */
public class ChallengeRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();

    /** FR-16 */
    public void getChallenges(DataCallback<List<Challenge>> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    /** FR-16 */
    public void create(Challenge challenge, DataCallback<String> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    /** FR-16 */
    public void join(String challengeId, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    /** FR-16 */
    public void leave(String challengeId, DataCallback<Void> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    /** FR-17: real-time listener; remember to remove it in onStop. */
    public void listenLeaderboard(String challengeId,
                                  DataCallback<List<ChallengeParticipant>> callback) {
        callback.onError(notImplemented()); // TODO (Member 6)
    }

    private static Exception notImplemented() {
        return new UnsupportedOperationException("Not implemented yet");
    }
}
