package com.umotion.app.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ThemeSettingTest {

    @Test
    public void fromName_readsEverySavedChoice() {
        for (ThemeSetting setting : ThemeSetting.values()) {
            assertEquals(setting, ThemeSetting.fromName(setting.name()));
        }
    }

    @Test
    public void fromName_followsThePhoneByDefault() {
        assertEquals(ThemeSetting.SYSTEM, ThemeSetting.fromName(null));
        assertEquals(ThemeSetting.SYSTEM, ThemeSetting.fromName("PURPLE"));
    }
}
