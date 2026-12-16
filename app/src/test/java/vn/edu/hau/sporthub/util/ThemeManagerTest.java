package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

public class ThemeManagerTest {

    @Test
    public void mapsModesToAppCompatConstants() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, ThemeManager.toNightMode(ThemeManager.Mode.SYSTEM));
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, ThemeManager.toNightMode(ThemeManager.Mode.LIGHT));
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, ThemeManager.toNightMode(ThemeManager.Mode.DARK));
    }

    @Test
    public void unknownOrMissingKeyFallsBackToSystem() {
        assertEquals(ThemeManager.Mode.SYSTEM, ThemeManager.fromKey(null));
        assertEquals(ThemeManager.Mode.SYSTEM, ThemeManager.fromKey("purple"));
        assertEquals(ThemeManager.Mode.DARK, ThemeManager.fromKey("DARK"));
    }
}
