package vn.edu.hau.sporthub.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

/** Chế độ giao diện Theo hệ thống / Sáng / Tối, lưu trong SharedPreferences. */
public final class ThemeManager {

    public enum Mode { SYSTEM, LIGHT, DARK }

    private static final String PREFS = "settings";
    private static final String KEY = "theme_mode";

    private ThemeManager() {
    }

    /** Đổi chế độ của app sang hằng số tương ứng của AppCompat. */
    public static int toNightMode(@NonNull Mode mode) {
        switch (mode) {
            case LIGHT:
                return AppCompatDelegate.MODE_NIGHT_NO;
            case DARK:
                return AppCompatDelegate.MODE_NIGHT_YES;
            default:
                return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    /** Đọc giá trị đã lưu; giá trị rỗng hoặc lạ (ví dụ do bản cũ để lại) thì coi là Theo hệ thống. */
    @NonNull
    public static Mode fromKey(@Nullable String key) {
        if (key == null) return Mode.SYSTEM;
        try {
            return Mode.valueOf(key);
        } catch (IllegalArgumentException e) {
            return Mode.SYSTEM;
        }
    }

    /** Chế độ đang lưu. */
    @NonNull
    public static Mode saved(@NonNull Context context) {
        return fromKey(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null));
    }

    /** Lưu chế độ mới và áp dụng ngay: AppCompat tự tạo lại các Activity đang mở với màu mới. */
    public static void apply(@NonNull Context context, @NonNull Mode mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode.name()).apply();
        setIfChanged(toNightMode(mode));
    }

    /** Gọi một lần khi app khởi động (trong Application.onCreate), trước khi Activity đầu tiên được vẽ. */
    public static void applySaved(@NonNull Context context) {
        setIfChanged(toNightMode(saved(context)));
    }

    private static void setIfChanged(int night) {
        if (AppCompatDelegate.getDefaultNightMode() != night) {
            AppCompatDelegate.setDefaultNightMode(night);
        }
    }
}
