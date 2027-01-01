package com.umotion.app.ui;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Light or dark mode, chosen on the Profile screen. Kept on this phone, not in the user's profile,
 * so it also applies to the login screen. The dark colours are in values-night/colors.xml.
 */
public enum ThemeSetting {

    /** Same as the phone's own dark mode setting. */
    SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT(AppCompatDelegate.MODE_NIGHT_NO),
    DARK(AppCompatDelegate.MODE_NIGHT_YES);

    private static final String PREFS = "theme";
    private static final String KEY = "mode";

    private final int nightMode;

    ThemeSetting(int nightMode) {
        this.nightMode = nightMode;
    }

    /** Call when the app starts, before any screen is shown. */
    public static void applySaved(Context context) {
        AppCompatDelegate.setDefaultNightMode(saved(context).nightMode);
    }

    public static ThemeSetting saved(Context context) {
        return fromName(prefs(context).getString(KEY, null));
    }

    /** Saves the choice and redraws the open screen in it. */
    public void choose(Context context) {
        prefs(context).edit().putString(KEY, name()).apply();
        AppCompatDelegate.setDefaultNightMode(nightMode);
    }

    /** SYSTEM if nothing, or something unknown, was saved. */
    static ThemeSetting fromName(String name) {
        for (ThemeSetting setting : values()) {
            if (setting.name().equals(name)) {
                return setting;
            }
        }
        return SYSTEM;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
