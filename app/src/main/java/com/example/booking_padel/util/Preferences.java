package com.example.booking_padel.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * SharedPreferences wrapper for app theme and lightweight user session state.
 */
public final class Preferences {

    public static final String PREFS_NAME = "smash_padel_prefs";
    public static final String KEY_DARK_MODE = "dark_mode";
    public static final String KEY_USER_NAME = "user_name";
    public static final String DEFAULT_USER_NAME = "Player";

    private Preferences() {
        // Utility class
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isDarkMode(Context context) {
        if (context == null) {
            return false;
        }
        return isDarkMode(getPrefs(context));
    }

    public static boolean isDarkMode(SharedPreferences prefs) {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public static void setDarkMode(Context context, boolean darkMode) {
        if (context == null) {
            return;
        }
        setDarkMode(getPrefs(context), darkMode);
    }

    public static void setDarkMode(SharedPreferences prefs, boolean darkMode) {
        prefs.edit().putBoolean(KEY_DARK_MODE, darkMode).apply();
    }

    public static void applySavedTheme(Context context) {
        AppCompatDelegate.setDefaultNightMode(resolveNightMode(isDarkMode(context)));
    }

    public static int resolveNightMode(boolean darkMode) {
        return darkMode
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO;
    }

    public static void setUserName(Context context, String name) {
        if (context == null) {
            return;
        }
        setUserName(getPrefs(context), name);
    }

    public static void setUserName(SharedPreferences prefs, String name) {
        if (name == null || name.trim().isEmpty()) {
            prefs.edit().remove(KEY_USER_NAME).apply();
            return;
        }
        prefs.edit().putString(KEY_USER_NAME, name.trim()).apply();
    }

    public static String getUserName(Context context) {
        if (context == null) {
            return DEFAULT_USER_NAME;
        }
        return getUserName(getPrefs(context));
    }

    public static String getUserName(SharedPreferences prefs) {
        String saved = prefs.getString(KEY_USER_NAME, DEFAULT_USER_NAME);
        if (saved == null || saved.trim().isEmpty()) {
            return DEFAULT_USER_NAME;
        }
        return saved;
    }

    public static void clearSession(Context context) {
        if (context == null) {
            return;
        }
        clearSession(getPrefs(context));
    }

    public static void clearSession(SharedPreferences prefs) {
        // Remove only session user name; preserve dark_mode theme preference.
        prefs.edit().remove(KEY_USER_NAME).apply();
    }
}
