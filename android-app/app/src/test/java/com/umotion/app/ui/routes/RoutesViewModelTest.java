package com.umotion.app.ui.routes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.Resource;
import com.umotion.app.data.model.Place;
import com.umotion.app.data.model.Route;
import com.umotion.app.data.model.Trip;
import com.umotion.app.data.model.Weather;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Unit tests for RoutesViewModel pure helpers (FR-07 place search/aliases). */
public class RoutesViewModelTest {

    @Test
    public void walkOf_copiesTheRouteAndTheWeatherNow() {
        Route route = new Route();
        route.id = "a-b-covered";
        route.fromPlaceId = "a";
        route.toPlaceId = "b";
        route.distanceKm = 1.65;
        route.coveredPercent = 47;
        Weather weather = new Weather();
        weather.now = Weather.Condition.RAIN;

        Trip back = RoutesViewModel.walkOf(route.startingFrom("b"), weather, "GRAB");

        assertEquals("a-b-covered", back.routeId);
        assertEquals("b", back.fromPlaceId);
        assertEquals("a", back.toPlaceId);
        assertEquals(1.65, back.distanceKm, 1e-9);
        assertEquals(Integer.valueOf(47), back.coveredPercent);
        assertEquals("RAIN", back.weather);
        assertEquals("GRAB", back.replacedMode);
    }

    @Test
    public void filterPlaces_emptyQuery_returnsAllPlaces() {
        List<Place> all = Arrays.asList(
                place("fsktm", "Faculty of Computer Science & Information Technology", Arrays.asList("FSKTM", "FCSIT")),
                place("main-library", "Main Library", Arrays.asList("Library", "Perpustakaan Utama"))
        );

        assertEquals(2, RoutesViewModel.filterPlaces(all, "").size());
        assertEquals(2, RoutesViewModel.filterPlaces(all, null).size());
        assertEquals(2, RoutesViewModel.filterPlaces(all, "   ").size());
    }

    @Test
    public void filterPlaces_matchesNameCaseInsensitively() {
        List<Place> all = Arrays.asList(
                place("fsktm", "Faculty of Computer Science & Information Technology", Collections.singletonList("FSKTM")),
                place("main-library", "Main Library", Collections.singletonList("Library"))
        );

        List<Place> result = RoutesViewModel.filterPlaces(all, "library");
        assertEquals(1, result.size());
        assertEquals("main-library", result.get(0).id);
    }

    @Test
    public void filterPlaces_matchesAliasCaseInsensitively() {
        List<Place> all = Arrays.asList(
                place("fsktm", "Faculty of Computer Science & Information Technology", Arrays.asList("FSKTM", "FCSIT")),
                place("main-library", "Main Library", Arrays.asList("Library", "Perpustakaan Utama"))
        );

        List<Place> result = RoutesViewModel.filterPlaces(all, "fcsit");
        assertEquals(1, result.size());
        assertEquals("fsktm", result.get(0).id);
    }

    @Test
    public void filterPlaces_noMatch_returnsEmptyList() {
        List<Place> all = Collections.singletonList(
                place("dtc", "Dewan Tunku Canselor", Collections.singletonList("DTC"))
        );

        assertTrue(RoutesViewModel.filterPlaces(all, "stadium").isEmpty());
        assertTrue(RoutesViewModel.filterPlaces(null, "dtc").isEmpty());
    }

    private static final List<Place> COLLEGES = Arrays.asList(
            place("science", "Faculty of Science", Collections.singletonList("Science")),
            place("sports-science", "Faculty of Sports & Exercise Science", Collections.singletonList("Sports Science")),
            place("kk10", "Kolej Kediaman Tun Ahmad Zaidi (KK10)", Collections.singletonList("KK10")),
            place("kk1", "Kolej Kediaman Pertama (KK1)", Collections.singletonList("KK1")));

    @Test
    public void filterPlaces_putsTheBestMatchFirst() {
        List<Place> result = RoutesViewModel.filterPlaces(COLLEGES, "kk1");
        assertEquals(2, result.size());
        assertEquals("kk1", result.get(0).id);
        assertEquals("kk10", result.get(1).id);
    }

    @Test
    public void matchPlace_acceptsAnExactAliasOrAnOnlyMatch() {
        assertEquals("kk1", RoutesViewModel.matchPlace(COLLEGES, " KK1 ").id);
        assertEquals("science", RoutesViewModel.matchPlace(COLLEGES, "science").id);
        assertEquals("kk10", RoutesViewModel.matchPlace(COLLEGES, "zaidi").id);
    }

    @Test
    public void matchPlace_unclearOrUnknownText_isNull() {
        assertNull(RoutesViewModel.matchPlace(COLLEGES, "kolej"));
        assertNull(RoutesViewModel.matchPlace(COLLEGES, "stadium"));
        assertNull(RoutesViewModel.matchPlace(COLLEGES, "  "));
        assertNull(RoutesViewModel.matchPlace(null, "kk1"));
    }

    @Test
    public void placesLoadState_emptySuccess_resetsIsLoadingToFalse() {
        RoutesViewModel.PlacesLoadState state = new RoutesViewModel.PlacesLoadState();
        state.onStart();
        assertTrue(state.isLoading);
        assertEquals(Resource.Status.LOADING, state.resource.status);

        state.onSuccess(Collections.emptyList());
        assertFalse(state.isLoading);
        assertEquals(Resource.Status.SUCCESS, state.resource.status);
        assertNotNull(state.resource.data);
        assertTrue(state.resource.data.isEmpty());
    }

    @Test
    public void placesLoadState_nullSuccess_resetsIsLoadingToFalseWithEmptyList() {
        RoutesViewModel.PlacesLoadState state = new RoutesViewModel.PlacesLoadState();
        state.onStart();
        assertTrue(state.isLoading);

        state.onSuccess(null);
        assertFalse(state.isLoading);
        assertEquals(Resource.Status.SUCCESS, state.resource.status);
        assertNotNull(state.resource.data);
        assertTrue(state.resource.data.isEmpty());
    }

    @Test
    public void placesLoadState_authGuardError_resetsIsLoadingToFalse() {
        RoutesViewModel.PlacesLoadState state = new RoutesViewModel.PlacesLoadState();
        state.onStart();
        assertTrue(state.isLoading);

        state.onError(new IllegalStateException("User must be signed in to load places."));
        assertFalse(state.isLoading);
        assertEquals(Resource.Status.ERROR, state.resource.status);
        assertEquals("User must be signed in to load places.", state.resource.message);
    }

    @Test
    public void placesLoadState_nullError_resetsIsLoadingWithFallbackMessage() {
        RoutesViewModel.PlacesLoadState state = new RoutesViewModel.PlacesLoadState();
        state.onStart();
        assertTrue(state.isLoading);

        state.onError(null);
        assertFalse(state.isLoading);
        assertEquals(Resource.Status.ERROR, state.resource.status);
        assertNotNull(state.resource.message);
        assertFalse(state.resource.message.trim().isEmpty());
    }

    @Test
    public void placeWithId_findsOnlyThatId() {
        List<Place> places = Arrays.asList(null, place("fsktm", "Computer Science", null),
                place("dtc", "fsktm", null));

        assertEquals("Computer Science", RoutesViewModel.placeWithId(places, "fsktm").name);
        assertNull(RoutesViewModel.placeWithId(places, "online"));
        assertNull(RoutesViewModel.placeWithId(places, null));
        assertNull(RoutesViewModel.placeWithId(null, "fsktm"));
    }

    private static Place place(String id, String name, List<String> aliases) {
        Place p = new Place();
        p.id = id;
        p.name = name;
        p.aliases = aliases;
        return p;
    }
}
