package com.umotion.app.data.repository;

import static org.junit.Assert.assertNull;

import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;

import org.junit.Test;

import java.util.Collections;

/**
 * Unit tests for RoutePlanner (FR-09). Owner: Member 3.
 * Run in Android Studio (right-click this file > Run) or: ./gradlew testDebugUnitTest
 * TODO (Member 3): add one test per rule in RoutePlanner (rain -> most covered, hazard -> skipped, ...).
 */
public class RoutePlannerTest {

    private final RoutePlanner planner = new RoutePlanner();

    @Test
    public void noRoutes_returnsNull() {
        assertNull(planner.choose(Collections.emptyList(), new Weather(),
                Collections.emptyList(), new UserProfile.Preferences(), null));
    }
}
