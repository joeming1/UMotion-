package com.umotion.app.ui.assistant;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TripQuery;
import com.umotion.app.data.model.Weather;

/** What the Ask screen shows after a question. Owner: Member 5. */
public class AssistantResult {

    public enum Kind {
        /** A route was chosen and explained (FR-14). */
        ROUTE,
        /** The start or destination is unclear: show the manual place picker (FR-15). */
        NEED_PLACES,
        /** Both places are known but there is no usable route between them. */
        NO_ROUTE
    }

    public Kind kind;
    public TripQuery query;
    @Nullable public Route route;
    @Nullable public Weather weather;
    public String fromName = "";
    public String toName = "";
    public String explanation = "";
    /** True if Gemini understood the question (false: matched place names, or picked by hand). */
    public boolean understoodByAi;
    /** True if the student picked the places from the lists (FR-15). */
    public boolean pickedByHand;
    /** True if the explanation text came from Gemini (false: fixed template). */
    public boolean explainedByAi;
    public long responseMs;
}
