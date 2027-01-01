package com.umotion.app.ui.reports;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.umotion.app.data.model.HazardReport;
import com.umotion.app.data.model.Route;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Unit tests for ReportsViewModel pure helpers (FR-16, FR-17). */
public class ReportsViewModelTest {

    private final Route fastest = route("a-b-fastest");
    private final Route covered = route("a-b-covered");

    @Test
    public void routeToSelect_theRouteTheUserCameFrom() {
        assertSame(covered, ReportsViewModel.routeToSelect(
                Arrays.asList(fastest, covered), "a-b-covered"));
    }

    @Test
    public void routeToSelect_theOnlyRoute() {
        assertSame(fastest, ReportsViewModel.routeToSelect(Collections.singletonList(fastest), null));
    }

    @Test
    public void routeToSelect_severalRoutes_userChooses() {
        List<Route> both = Arrays.asList(fastest, covered);
        assertNull(ReportsViewModel.routeToSelect(both, null));
        assertNull(ReportsViewModel.routeToSelect(both, "deleted-route"));
    }

    @Test
    public void routeToSelect_noRoutes() {
        assertNull(ReportsViewModel.routeToSelect(null, "a-b-fastest"));
        assertNull(ReportsViewModel.routeToSelect(Collections.emptyList(), "a-b-fastest"));
    }

    @Test
    public void routeIdsToLoad_eachNewRouteOnce() {
        Map<String, Route> loaded = new HashMap<>();
        loaded.put("a-b-fastest", fastest);
        loaded.put("failed-before", null);

        assertEquals(new HashSet<>(Arrays.asList("a-b-covered", "failed-before")),
                ReportsViewModel.routeIdsToLoad(Arrays.asList(report("a-b-covered"),
                        report("a-b-covered"), report("a-b-fastest"), report("failed-before")), loaded));
    }

    @Test
    public void routeIdsToLoad_skipsIdsFirestoreCannotRead() {
        assertEquals(Collections.emptySet(), ReportsViewModel.routeIdsToLoad(
                Arrays.asList(report("KK12/FSKTM"), report(" "), report(null)), new HashMap<>()));
    }

    private static Route route(String id) {
        Route route = new Route();
        route.id = id;
        return route;
    }

    private static HazardReport report(String routeId) {
        HazardReport report = new HazardReport();
        report.routeId = routeId;
        return report;
    }
}
