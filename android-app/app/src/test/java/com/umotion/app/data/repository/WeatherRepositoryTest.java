package com.umotion.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.umotion.app.data.model.Weather;
import com.umotion.app.data.model.Weather.Condition;

import org.junit.Test;

/** Unit tests for WeatherRepository's pure helpers (FR-10). Owner: Member 4. */
public class WeatherRepositoryTest {

    // ---- classifyNow ----

    @Test
    public void now_dryAndMild_isClear() {
        assertEquals(Condition.CLEAR, WeatherRepository.classifyNow(0, 2, 32));
    }

    @Test
    public void now_measuredRain_isRain() {
        assertEquals(Condition.RAIN, WeatherRepository.classifyNow(0.1, 3, 30));
    }

    @Test
    public void now_rainCodeWithoutMeasuredRain_isRain() {
        assertEquals(Condition.RAIN, WeatherRepository.classifyNow(0, 95, 30));
    }

    @Test
    public void now_veryHot_isHot() {
        assertEquals(Condition.HOT, WeatherRepository.classifyNow(0, 1, 38));
    }

    @Test
    public void now_rainBeatsHeat() {
        assertEquals(Condition.RAIN, WeatherRepository.classifyNow(1.5, 61, 40));
    }

    // ---- classifyNextHour ----

    @Test
    public void nextHour_lowChance_isClear() {
        assertEquals(Condition.CLEAR, WeatherRepository.classifyNextHour(49, 33));
    }

    @Test
    public void nextHour_highChance_isRain() {
        assertEquals(Condition.RAIN, WeatherRepository.classifyNextHour(50, 33));
    }

    @Test
    public void nextHour_hot_isHot() {
        assertEquals(Condition.HOT, WeatherRepository.classifyNextHour(10, 39));
    }

    // ---- isRainCode ----

    @Test
    public void rainCodes() {
        assertTrue(WeatherRepository.isRainCode(51));   // light drizzle
        assertTrue(WeatherRepository.isRainCode(63));   // moderate rain
        assertTrue(WeatherRepository.isRainCode(81));   // rain showers
        assertTrue(WeatherRepository.isRainCode(99));   // thunderstorm with hail
        assertFalse(WeatherRepository.isRainCode(0));   // clear sky
        assertFalse(WeatherRepository.isRainCode(3));   // overcast
        assertFalse(WeatherRepository.isRainCode(45));  // fog
    }

    // ---- simulateRain ----

    @Test
    public void simulatedRain_isBadForWalking() {
        Weather weather = WeatherRepository.simulatedRain();
        assertEquals(Condition.RAIN, weather.now);
        assertEquals(100, weather.rainProbabilityNextHour);
        assertTrue(weather.isBadForWalking());
    }
}
