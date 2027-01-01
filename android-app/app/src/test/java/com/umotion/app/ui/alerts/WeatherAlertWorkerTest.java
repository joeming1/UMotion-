package com.umotion.app.ui.alerts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.model.TimetableSlot;
import com.umotion.app.data.model.UserProfile;
import com.umotion.app.data.model.Weather;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Unit tests for WeatherAlertWorker's decision logic (FR-11). Owner: Member 4. */
public class WeatherAlertWorkerTest {

    private static final LocalDateTime MON_09_40 = LocalDateTime.of(2026, 12, 21, 9, 40);

    private static UserProfile.AlertSettings settings(long minutesBefore) {
        UserProfile.AlertSettings s = new UserProfile.AlertSettings();   // on, 22:00-07:00 quiet
        s.minutesBeforeClass = minutesBefore;
        return s;
    }

    private static TimetableSlot classAt(String start) {
        TimetableSlot slot = new TimetableSlot();
        slot.id = "slot1";
        slot.courseCode = "WIA2007";
        slot.dayOfWeek = 1;
        slot.startTime = start;
        slot.endTime = "12:00";
        return slot;
    }

    private static Weather rain() {
        Weather w = new Weather();
        w.nextHour = Weather.Condition.RAIN;
        return w;
    }

    @Test
    public void rainAndClassWithinWindow_alerts() {
        assertTrue(WeatherAlertWorker.shouldAlert(settings(30), classAt("10:00"), rain(), MON_09_40));
    }

    @Test
    public void clearWeather_noAlert() {
        assertFalse(WeatherAlertWorker.shouldAlert(settings(30), classAt("10:00"), new Weather(), MON_09_40));
    }

    @Test
    public void classTooFarAway_noAlert() {
        assertFalse(WeatherAlertWorker.shouldAlert(settings(30), classAt("11:00"), rain(), MON_09_40));
    }

    @Test
    public void shortSetting_stillUsesFifteenMinuteWindow() {
        // Setting is 10 min, but the worker runs every 15 min, so 15 min ahead still alerts.
        assertTrue(WeatherAlertWorker.shouldAlert(settings(10), classAt("09:55"), rain(), MON_09_40));
        assertFalse(WeatherAlertWorker.shouldAlert(settings(10), classAt("09:56"), rain(), MON_09_40));
    }

    @Test
    public void alertsOff_noAlert() {
        UserProfile.AlertSettings off = settings(30);
        off.enabled = false;
        assertFalse(WeatherAlertWorker.shouldAlert(off, classAt("10:00"), rain(), MON_09_40));
    }

    @Test
    public void quietHours_noAlert() {
        LocalDateTime late = LocalDateTime.of(2026, 12, 21, 22, 30);
        assertFalse(WeatherAlertWorker.shouldAlert(settings(30), classAt("22:45"), rain(), late));
    }

    @Test
    public void noClass_noAlert() {
        assertFalse(WeatherAlertWorker.shouldAlert(settings(30), null, rain(), MON_09_40));
    }

    @Test
    public void onlineClass_noAlert() {
        TimetableSlot online = classAt("10:00");
        online.placeId = TimetableSlot.ONLINE_PLACE_ID;
        assertFalse(WeatherAlertWorker.shouldAlert(settings(30), online, rain(), MON_09_40));
    }

    @Test
    public void minutesUntil() {
        assertEquals(Long.valueOf(20), WeatherAlertWorker.minutesUntil("10:00", LocalTime.of(9, 40, 30)));
        assertEquals(Long.valueOf(20), WeatherAlertWorker.minutesUntil("10:00", LocalTime.of(9, 40)));
        assertNull(WeatherAlertWorker.minutesUntil("bad", LocalTime.of(9, 40)));
    }

    @Test
    public void alertKey_isPerClassPerDay() {
        assertEquals("2026-12-21|slot1|10:00",
                WeatherAlertWorker.alertKey(classAt("10:00"), LocalDate.of(2026, 12, 21)));
    }
}
