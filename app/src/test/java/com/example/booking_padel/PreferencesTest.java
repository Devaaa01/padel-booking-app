package com.example.booking_padel;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.booking_padel.ui.PadelCourtHeroView;
import com.example.booking_padel.util.Preferences;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * JVM unit tests for Preferences and PadelCourtHeroView pure helpers (no Robolectric).
 */
public class PreferencesTest {

    @Test
    public void testConstantsAndNightModeResolution() {
        assertEquals("smash_padel_prefs", Preferences.PREFS_NAME);
        assertEquals("dark_mode", Preferences.KEY_DARK_MODE);
        assertEquals("user_name", Preferences.KEY_USER_NAME);
        assertEquals("Player", Preferences.DEFAULT_USER_NAME);

        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, Preferences.resolveNightMode(false));
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, Preferences.resolveNightMode(true));
    }

    @Test
    public void testNullContextSafety() {
        assertFalse(Preferences.isDarkMode((Context) null));
        assertEquals("Player", Preferences.getUserName((Context) null));
        Preferences.setDarkMode((Context) null, true);
        Preferences.setUserName((Context) null, "Rafi");
        Preferences.clearSession((Context) null);
    }

    @Test
    public void testDarkModeAndUserSessionBehavior() {
        InMemoryPrefs prefs = new InMemoryPrefs();

        assertFalse(Preferences.isDarkMode(prefs));
        assertEquals("Player", Preferences.getUserName(prefs));

        Preferences.setDarkMode(prefs, true);
        Preferences.setUserName(prefs, "  Rafi Ahmad  ");

        assertTrue(Preferences.isDarkMode(prefs));
        assertEquals("Rafi Ahmad", Preferences.getUserName(prefs));

        Preferences.clearSession(prefs);

        // Session name cleared to default while dark mode preference is preserved.
        assertEquals("Player", Preferences.getUserName(prefs));
        assertTrue(Preferences.isDarkMode(prefs));

        Preferences.setUserName(prefs, "   ");
        assertEquals("Player", Preferences.getUserName(prefs));

        Preferences.setDarkMode(prefs, false);
        assertFalse(Preferences.isDarkMode(prefs));
    }

    @Test
    public void testHeroShadowScaleBounds() {
        assertEquals(1.0f, PadelCourtHeroView.computeShadowScale(0.04f), 0.0001f);
        float mid = PadelCourtHeroView.computeShadowScale(0.34f);
        assertTrue(mid > 0.35f && mid < 1.0f);
        assertEquals(0.35f, PadelCourtHeroView.computeShadowScale(1.0f), 0.0001f);
    }

    private static final class InMemoryPrefs implements SharedPreferences {
        private final Map<String, Object> map = new HashMap<>();

        @Override
        public Map<String, ?> getAll() {
            return new HashMap<>(map);
        }

        @Override
        public String getString(String key, String defValue) {
            Object v = map.get(key);
            return v instanceof String ? (String) v : defValue;
        }

        @Override
        @SuppressWarnings("unchecked")
        public Set<String> getStringSet(String key, Set<String> defValues) {
            Object v = map.get(key);
            return v instanceof Set ? (Set<String>) v : defValues;
        }

        @Override
        public int getInt(String key, int defValue) {
            Object v = map.get(key);
            return v instanceof Integer ? (Integer) v : defValue;
        }

        @Override
        public long getLong(String key, long defValue) {
            Object v = map.get(key);
            return v instanceof Long ? (Long) v : defValue;
        }

        @Override
        public float getFloat(String key, float defValue) {
            Object v = map.get(key);
            return v instanceof Float ? (Float) v : defValue;
        }

        @Override
        public boolean getBoolean(String key, boolean defValue) {
            Object v = map.get(key);
            return v instanceof Boolean ? (Boolean) v : defValue;
        }

        @Override
        public boolean contains(String key) {
            return map.containsKey(key);
        }

        @Override
        public Editor edit() {
            return new Editor() {
                private final Map<String, Object> pending = new HashMap<>();
                private boolean clearAll = false;

                @Override
                public Editor putString(String key, String value) {
                    pending.put(key, value);
                    return this;
                }

                @Override
                public Editor putStringSet(String key, Set<String> values) {
                    pending.put(key, values);
                    return this;
                }

                @Override
                public Editor putInt(String key, int value) {
                    pending.put(key, value);
                    return this;
                }

                @Override
                public Editor putLong(String key, long value) {
                    pending.put(key, value);
                    return this;
                }

                @Override
                public Editor putFloat(String key, float value) {
                    pending.put(key, value);
                    return this;
                }

                @Override
                public Editor putBoolean(String key, boolean value) {
                    pending.put(key, value);
                    return this;
                }

                @Override
                public Editor remove(String key) {
                    pending.put(key, this);
                    return this;
                }

                @Override
                public Editor clear() {
                    clearAll = true;
                    return this;
                }

                @Override
                public boolean commit() {
                    apply();
                    return true;
                }

                @Override
                public void apply() {
                    if (clearAll) {
                        map.clear();
                    }
                    for (Map.Entry<String, Object> entry : pending.entrySet()) {
                        if (entry.getValue() == this) {
                            map.remove(entry.getKey());
                        } else {
                            map.put(entry.getKey(), entry.getValue());
                        }
                    }
                }
            };
        }

        @Override
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        }

        @Override
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        }
    }
}
