package com.umotion.app.data.model;

/** Current / upcoming weather on campus (from the weather API, not stored). Owner: Member 4. */
public class Weather {

    public enum Condition { CLEAR, RAIN, HOT }

    public Condition now = Condition.CLEAR;
    public Condition nextHour = Condition.CLEAR;
    public double temperatureC;
    public double feelsLikeC;
    public int rainProbabilityNextHour;   // 0-100

    /** True if walking outside now or within the next hour is a bad idea. */
    public boolean isBadForWalking() {
        return now != Condition.CLEAR || nextHour != Condition.CLEAR;
    }
}
