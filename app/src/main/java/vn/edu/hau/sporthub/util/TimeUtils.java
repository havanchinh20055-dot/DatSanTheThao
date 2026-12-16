package vn.edu.hau.sporthub.util;

import java.util.Locale;

/** Thời gian tính bằng phút trong ngày (0 = 00:00, 1440 = 24:00). Giai đoạn 3 thêm isOverlap. */
public final class TimeUtils {
    private TimeUtils() {
    }

    /** 360 → "06:00", 1350 → "22:30". */
    public static String formatMinute(int minuteOfDay) {
        return String.format(Locale.ROOT, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60);
    }
}
