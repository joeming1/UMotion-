package com.umotion.app.data.assistant;

import androidx.annotation.Nullable;

import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.TripQuery;
import com.umotion.app.data.model.Weather;

/**
 * FR-15 fallback: a fixed-template explanation used when the AI can't answer, so the student
 * always gets a reason for the route. Built only from the route's measured facts.
 * Pure Java, unit-tested. Owner: Member 5.
 */
public final class RouteExplainer {

    private RouteExplainer() { }

    public static String explain(Route route, @Nullable Weather weather, TripQuery query) {
        StringBuilder sb = new StringBuilder();
        sb.append("Take the ").append(AssistantPrompts.labelText(route.label))
          .append(" route: about ").append(route.minutes).append(" min, ")
          .append(route.coveredPercent).append("% under a roof");
        sb.append(route.hasStairs ? ", with stairs." : ", no stairs.");

        boolean rain = weather != null
                && (weather.now == Weather.Condition.RAIN || weather.nextHour == Weather.Condition.RAIN);
        boolean hot = weather != null
                && (weather.now == Weather.Condition.HOT || weather.nextHour == Weather.Condition.HOT);

        if (rain && route.coveredPercent >= 50) {
            sb.append(" Rain is expected, and most of this route is covered.");
        } else if (rain) {
            sb.append(" Rain is expected and parts of this route are open, so bring an umbrella.");
        } else if (hot && route.shadedPercent >= 50) {
            sb.append(" It's hot, and most of this route is shaded.");
        } else if (hot) {
            sb.append(" It's hot and parts of this route are in the sun, so bring water.");
        } else if (query.avoidRain || query.avoidHeat) {
            sb.append(" This is the most sheltered option we have for this trip.");
        }

        if (query.maxMinutes != null && route.minutes > query.maxMinutes) {
            sb.append(" Note: it takes longer than your ").append(query.maxMinutes)
              .append("-minute limit.");
        }
        if (weather == null) {
            sb.append(" Weather info isn't available right now.");
        }
        return sb.toString();
    }
}
