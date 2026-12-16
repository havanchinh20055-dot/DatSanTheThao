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

    /** Ô giờ 30 phút: làm tròn về mốc 30 phút gần nhất, tối đa 1440 (23:50 → 24:00). */
    public static int roundToHalfHour(int minuteOfDay) {
        return Math.min(1440, (minuteOfDay + 15) / 30 * 30);
    }
}
