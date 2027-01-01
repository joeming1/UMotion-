package com.umotion.app.data.model;

/**
 * A trip question understood by the AI assistant, e.g.
 * "15 min from KK8 to FSKTM, don't want to get wet" -> from=kk8, to=fsktm, maxMinutes=15, avoidRain=true.
 * Not stored. Owner: Member 5.
 */
public class TripQuery {

    public String fromPlaceId;
    public String toPlaceId;
    public Integer maxMinutes;      // null if not mentioned
    public boolean avoidRain;
    public boolean avoidHeat;
    /** True if the question is about the next class ("bila nak gerak for my next class?"). */
    public boolean nextClass;

    /** Both places are known. */
    public boolean isComplete() {
        return fromPlaceId != null && toPlaceId != null;
    }
}
