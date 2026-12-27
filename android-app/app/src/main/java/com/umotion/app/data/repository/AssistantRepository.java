package com.umotion.app.data.repository;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.Timestamp;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerationConfig;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.type.Schema;
import com.google.firebase.firestore.FirebaseFirestore;
import com.umotion.app.data.DataCallback;
import com.umotion.app.data.FirestorePaths;
import com.umotion.app.data.assistant.AssistantPrompts;
import com.umotion.app.data.assistant.TripQueryValidator;
import com.umotion.app.data.model.AssistantEntry;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TripQuery;
import com.umotion.app.data.model.Weather;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Owner: Member 5. Public methods are the module's data contract: other modules call them.
 * Agree any signature change with the members who call it.
 *
 * Talks to Gemini through Firebase AI Logic (Gemini Developer API). No API key is stored in
 * the app: Firebase holds it, and App Check protects the endpoint (NFR-02).
 *
 * Rule: the AI never invents routes. It only (1) understands the question and
 * (2) explains a route that RoutePlanner already chose. The prompts are in AssistantPrompts.
 */
public class AssistantRepository {

    /**
     * Gemini model used for both calls. A fast, cheap "flash-lite" model is enough for this.
     * If Google retires it, pick a current one from
     * https://firebase.google.com/docs/ai-logic/models and change only this line.
     */
    public static final String MODEL_NAME = "gemini-3.5-flash-lite";

    /** NFR-01: AI answers within 8 s, otherwise the app falls back (FR-15). */
    public static final long AI_TIMEOUT_SECONDS = 8;

    private static final ScheduledExecutorService TIMEOUTS =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "assistant-timeout");
                t.setDaemon(true);
                return t;
            });

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AuthRepository auth = new AuthRepository();
    private final Executor mainThread = new Handler(Looper.getMainLooper())::post;

    private GenerativeModelFutures explainModel;   // created on first use

    /**
     * FR-13: turn a free-text question into a TripQuery.
     * The AI may only answer with place ids from {@code places}; anything else becomes null
     * (see TripQueryValidator), so check {@link TripQuery#isComplete()} on the result.
     * Errors (no network, App Check, quota, timeout) go to onError: use the fallback then.
     */
    public void understand(String question, List<Place> places, DataCallback<TripQuery> callback) {
        if (question == null || question.trim().isEmpty()) {
            callback.onError(new IllegalArgumentException("Question is empty"));
            return;
        }
        List<String> ids = new ArrayList<>();
        for (Place place : places) {
            if (place.id != null) ids.add(place.id);
        }
        if (ids.isEmpty()) {
            callback.onError(new IllegalStateException("No campus places loaded"));
            return;
        }

        GenerativeModelFutures model = understandModel(ids);
        String prompt = AssistantPrompts.understand(question, places);
        run(model, prompt, new DataCallback<String>() {
            @Override
            public void onSuccess(String text) {
                try {
                    callback.onSuccess(parseTripQuery(text, ids));
                } catch (JSONException e) {
                    callback.onError(e);
                }
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }

    /** FR-14: a short explanation of why this route was chosen, given the weather. */
    public void explain(Route route, Weather weather, TripQuery query, DataCallback<String> callback) {
        explain(route, weather, query, null, route.fromPlaceId, route.toPlaceId, callback);
    }

    /**
     * FR-14, with the student's question (so the AI answers in the same language style)
     * and the place names to use. On error, show RouteExplainer's text instead (FR-15).
     */
    public void explain(Route route, @Nullable Weather weather, TripQuery query,
                        @Nullable String question, String fromName, String toName,
                        DataCallback<String> callback) {
        explain(route, weather, query, question, fromName, toName, null, callback);
    }

    /** Same, with extra facts for the AI (e.g. the next class and leave-by time). */
    public void explain(Route route, @Nullable Weather weather, TripQuery query,
                        @Nullable String question, String fromName, String toName,
                        @Nullable String extraFacts, DataCallback<String> callback) {
        String prompt = AssistantPrompts.explain(route, weather, query, question, fromName, toName,
                extraFacts);
        run(explainModel(), prompt, new DataCallback<String>() {
            @Override
            public void onSuccess(String text) {
                String answer = text == null ? "" : text.trim();
                if (answer.isEmpty()) {
                    callback.onError(new IllegalStateException("Empty AI answer"));
                } else {
                    callback.onSuccess(answer);
                }
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }

    /** FR-15: save the question and result to users/{uid}/assistantHistory (for evaluation). */
    public void saveEntry(AssistantEntry entry, DataCallback<Void> callback) {
        String uid = auth.getCurrentUid();
        if (uid == null) {
            callback.onError(new IllegalStateException("Not signed in"));
            return;
        }
        if (entry.createdAt == null) entry.createdAt = Timestamp.now();
        db.collection(FirestorePaths.USERS)
                .document(uid)
                .collection(FirestorePaths.ASSISTANT_HISTORY)
                .add(entry)
                .addOnSuccessListener(ref -> callback.onSuccess(null))
                .addOnFailureListener(callback::onError);
    }

    // ---------------------------------------------------------------------------------------

    /** Model for FR-13: JSON output restricted to the known place ids (structured output). */
    private GenerativeModelFutures understandModel(List<String> placeIds) {
        List<String> allowed = new ArrayList<>(placeIds);
        allowed.add(TripQueryValidator.UNKNOWN);

        Map<String, Schema> fields = new HashMap<>();
        fields.put("fromPlaceId", Schema.enumeration(allowed, "Start place id, or UNKNOWN"));
        fields.put("toPlaceId", Schema.enumeration(allowed, "Destination place id, or UNKNOWN"));
        fields.put("maxMinutes", Schema.numInt("Time limit in minutes, 0 if not given"));
        fields.put("avoidRain", booleanSchema("Student wants to stay dry"));
        fields.put("avoidHeat", booleanSchema("Student wants to avoid the heat"));
        fields.put("nextClass", booleanSchema("Student asks about their next class / when to leave for class"));

        GenerationConfig.Builder config = new GenerationConfig.Builder();
        config.setResponseMimeType("application/json");
        config.setResponseSchema(Schema.obj(fields));
        return model(config.build());
    }

    /**
     * Same as Kotlin's Schema.boolean(description). Java can't call that method because
     * "boolean" is a Java keyword, so this builds the same object directly.
     */
    private static Schema booleanSchema(String description) {
        return new Schema("BOOLEAN", description, null, false, null, null, null, null,
                null, null, null, null, null, null);
    }

    /** Model for FR-14: short plain text. */
    private GenerativeModelFutures explainModel() {
        if (explainModel == null) {
            // No output-token cap: thinking models count their reasoning toward it, which can
            // cut the answer off. The prompt already asks for under 60 words.
            explainModel = model(new GenerationConfig.Builder().build());
        }
        return explainModel;
    }

    private static GenerativeModelFutures model(GenerationConfig config) {
        GenerativeModel ai = FirebaseAI.getInstance(GenerativeBackend.googleAI())
                .generativeModel(MODEL_NAME, config);
        return GenerativeModelFutures.from(ai);
    }

    /** Sends one prompt, with the NFR-01 timeout; the callback runs on the main thread. */
    private void run(GenerativeModelFutures model, String prompt, DataCallback<String> callback) {
        Content content = new Content.Builder().addText(prompt).build();
        ListenableFuture<GenerateContentResponse> future;
        try {
            future = Futures.withTimeout(model.generateContent(content),
                    AI_TIMEOUT_SECONDS, TimeUnit.SECONDS, TIMEOUTS);
        } catch (RuntimeException e) {
            callback.onError(e);
            return;
        }
        Futures.addCallback(future, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse response) {
                callback.onSuccess(response == null ? null : response.getText());
            }

            @Override
            public void onFailure(@NonNull Throwable t) {
                callback.onError(t instanceof Exception ? (Exception) t : new Exception(t));
            }
        }, mainThread);
    }

    /** Reads the JSON answer and validates it against the known place ids. */
    static TripQuery parseTripQuery(@Nullable String text, List<String> knownIds) throws JSONException {
        if (text == null) throw new JSONException("Empty AI answer");
        String json = text.trim();
        // Some models wrap JSON in ``` fences even in JSON mode.
        int start = json.indexOf('{');
        int end = json.lastIndexOf('}');
        if (start < 0 || end < start) throw new JSONException("No JSON object in AI answer");
        JSONObject obj = new JSONObject(json.substring(start, end + 1));
        Integer minutes = obj.has("maxMinutes") && !obj.isNull("maxMinutes")
                ? obj.optInt("maxMinutes", 0) : null;
        return TripQueryValidator.validate(
                obj.optString("fromPlaceId", null),
                obj.optString("toPlaceId", null),
                minutes,
                obj.optBoolean("avoidRain", false),
                obj.optBoolean("avoidHeat", false),
                obj.optBoolean("nextClass", false),
                knownIds);
    }
}
