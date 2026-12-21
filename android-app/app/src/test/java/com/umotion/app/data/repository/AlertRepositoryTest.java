package com.umotion.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.model.UserProfile;

import org.junit.Test;

import java.time.LocalTime;

/** Unit tests for AlertRepository's pure helpers (FR-11, FR-12). Owner: Member 4. */
public class AlertRepositoryTest {

    private static UserProfile.AlertSettings quiet(String start, String end) {
        UserProfile.AlertSettings settings = new UserProfile.AlertSettings();
        settings.quietStart = start;
        settings.quietEnd = end;
        return settings;
    }

    // ---- validate ----

    @Test
    public void defaults_areValid() {
        assertNull(AlertRepository.validate(new UserProfile.AlertSettings()));
    }

    @Test
    public void missing_isInvalid() {
        assertNotNull(AlertRepository.validate(null));
    }

    @Test
    public void minutesOutOfRange_isInvalid() {
        UserProfile.AlertSettings settings = new UserProfile.AlertSettings();
        settings.minutesBeforeClass = 4;
        assertNotNull(AlertRepository.validate(settings));
        settings.minutesBeforeClass = 121;
        assertNotNull(AlertRepository.validate(settings));
        settings.minutesBeforeClass = 120;
        assertNull(AlertRepository.validate(settings));
    }

    @Test
    public void badQuietTime_isInvalid() {
        assertNotNull(AlertRepository.validate(quiet("25:00", "07:00")));
        assertNotNull(AlertRepository.validate(quiet("22:00", null)));
    }

    // ---- isQuietTime ----

    @Test
    public void quietHours_acrossMidnight() {
        UserProfile.AlertSettings s = quiet("22:00", "07:00");
        assertTrue(AlertRepository.isQuietTime(s, LocalTime.of(22, 0)));
        assertTrue(AlertRepository.isQuietTime(s, LocalTime.of(2, 30)));
        assertFalse(AlertRepository.isQuietTime(s, LocalTime.of(7, 0)));
        assertFalse(AlertRepository.isQuietTime(s, LocalTime.of(12, 0)));
    }

    @Test
    public void quietHours_sameDay() {
        UserProfile.AlertSettings s = quiet("13:00", "14:00");
        assertTrue(AlertRepository.isQuietTime(s, LocalTime.of(13, 30)));
        assertFalse(AlertRepository.isQuietTime(s, LocalTime.of(14, 0)));
        assertFalse(AlertRepository.isQuietTime(s, LocalTime.of(9, 0)));
    }

    @Test
    public void quietHours_noneWhenStartEqualsEndOrMissing() {
        assertFalse(AlertRepository.isQuietTime(quiet("22:00", "22:00"), LocalTime.of(22, 0)));
        assertFalse(AlertRepository.isQuietTime(quiet(null, "07:00"), LocalTime.of(3, 0)));
        assertFalse(AlertRepository.isQuietTime(null, LocalTime.of(3, 0)));
    }

    // ---- normalizeTime ----

    @Test
    public void normalizeTime_padsHour() {
        assertEquals("07:00", AlertRepository.normalizeTime("7:00"));
        assertNull(AlertRepository.normalizeTime("seven"));
    }
}
