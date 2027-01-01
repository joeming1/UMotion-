package com.umotion.app.ui.assistant;

import androidx.annotation.Nullable;

import com.umotion.app.data.assistant.ClassTrip;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.model.TripQuery;
import com.umotion.app.data.model.Weather;

import java.time.LocalTime;

/** What the Ask screen shows after a question. Owner: Member 5. */
public class AssistantResult {

    public enum Kind {
        /** A route was chosen and explained (FR-14). */
        ROUTE,
        /** The start or destination is unclear: show the manual place picker (FR-15). */
        NEED_PLACES,
        /** Both places are known but there is no route between them in the database. */
        NO_ROUTE,
        /** There are routes, but each one has an active problem report. */
        ALL_REPORTED,
        /** There are usable routes, but none within the student's time limit. */
        TOO_LONG,
        /** The student asked about their next class, but there is none left today. */
        NO_CLASS,
        /** The student asked about their next class, but it is online: nowhere to walk to. */
        ONLINE_CLASS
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

    /** How the start place was guessed when the student didn't give one; null if they gave it. */
    @Nullable public ClassTrip.StartReason startReason;
    /** Course code of the class the student is in / just left (startReason CURRENT_CLASS). */
    @Nullable public String startCourse;

    /** The next class, if the question was about it. */
    @Nullable public TimetableSlot nextClass;
    @Nullable public LocalTime classStart;
    /** When to leave for the next class (class start − walk − buffer). */
    @Nullable public LocalTime leaveBy;
    /** True if the leave-by time has already passed. */
    public boolean late;
}
