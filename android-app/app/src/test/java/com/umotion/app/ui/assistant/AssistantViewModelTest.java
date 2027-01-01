package com.umotion.app.ui.assistant;

import static org.junit.Assert.assertEquals;

import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.repository.RoutePlanner;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The reason given when no route can be recommended (FR-14). */
public class AssistantViewModelTest {

    private final RoutePlanner planner = new RoutePlanner();
    private final List<Route> routes = Arrays.asList(route("fastest", 17), route("covered", 18));

    @Test
    public void everyRouteReported() {
        assertEquals(AssistantResult.Kind.ALL_REPORTED, AssistantViewModel.whyNoRoute(
                planner, routes, Arrays.asList(report("fastest"), report("covered"))));
    }

    @Test
    public void timeLimitTooShort() {
        assertEquals(AssistantResult.Kind.TOO_LONG, AssistantViewModel.whyNoRoute(
                planner, routes, Collections.emptyList()));
        assertEquals(AssistantResult.Kind.TOO_LONG, AssistantViewModel.whyNoRoute(
                planner, routes, Collections.singletonList(report("fastest"))));
    }

    private static Route route(String id, long minutes) {
        Route route = new Route();
        route.id = id;
        route.minutes = minutes;
        return route;
    }

    private static HazardReport report(String routeId) {
        HazardReport report = new HazardReport();
        report.routeId = routeId;
        return report;
    }
}
