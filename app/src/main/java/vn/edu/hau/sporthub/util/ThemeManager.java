package vn.edu.hau.sporthub.util;

import android.app.UiModeManager;
import android.content.Context;
import android.os.Build;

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

    /**
     * Đổi chế độ sang hằng số của {@link UiModeManager}. Từ Android 12, màn chờ (splash) do hệ thống
     * vẽ trước khi app kịp chạy, nên chỉ đổi trong AppCompat là chưa đủ: phải báo cho hệ thống biết,
     * nếu không người chọn "Tối" trên máy đang sáng sẽ thấy màn chờ sáng rồi mới chuyển tối.
     */
    public static int toSystemNightMode(@NonNull Mode mode) {
        switch (mode) {
            case LIGHT:
                return UiModeManager.MODE_NIGHT_NO;
            case DARK:
                return UiModeManager.MODE_NIGHT_YES;
            default:
                return UiModeManager.MODE_NIGHT_AUTO; // theo hệ thống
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
        tellSystem(context, mode);
    }

    /** Gọi một lần khi app khởi động (trong Application.onCreate), trước khi Activity đầu tiên được vẽ. */
    public static void applySaved(@NonNull Context context) {
        Mode mode = saved(context);
        setIfChanged(toNightMode(mode));
        tellSystem(context, mode);
    }

    /** Android 12+: hệ thống ghi nhớ chế độ của app và dùng nó cho màn chờ ở những lần mở sau. */
    private static void tellSystem(@NonNull Context context, @NonNull Mode mode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return; // Android 11 trở xuống: không hỗ trợ
        UiModeManager ui = context.getSystemService(UiModeManager.class);
        if (ui != null) {
            ui.setApplicationNightMode(toSystemNightMode(mode));
        }
    }

    private static void setIfChanged(int night) {
        if (AppCompatDelegate.getDefaultNightMode() != night) {
            AppCompatDelegate.setDefaultNightMode(night);
        }
    }
}
