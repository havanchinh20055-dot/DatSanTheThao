package vn.edu.hau.datsan.util;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

/** Chế độ sáng/tối: Theo hệ thống / Sáng / Tối, lưu trong SharedPreferences. */
public final class ThemeManager {
    public enum Mode { SYSTEM, LIGHT, DARK }

    private static final String PREFS = "settings";
    private static final String KEY = "theme_mode";

    private ThemeManager() {
    }

    public static Mode get(Context context) {
        String v = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, Mode.SYSTEM.name());
        try {
            return Mode.valueOf(v);
        } catch (IllegalArgumentException e) {
            return Mode.SYSTEM;
        }
    }

    public static void set(Context context, Mode mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode.name()).apply();
        apply(context);
    }

    public static void apply(Context context) {
        int night;
        switch (get(context)) {
            case LIGHT:
                night = AppCompatDelegate.MODE_NIGHT_NO;
                break;
            case DARK:
                night = AppCompatDelegate.MODE_NIGHT_YES;
                break;
            default:
                night = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
                break;
        }
        if (AppCompatDelegate.getDefaultNightMode() != night) {
            AppCompatDelegate.setDefaultNightMode(night);
        }
    }
}
