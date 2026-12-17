package vn.edu.hau.sporthub.util;

/** Thang trục dọc và cột nổi bật của biểu đồ cột. Lớp thuần Java, có unit test. */
public final class ChartScale {
    /** Các bước "đẹp" nhân 10: 1; 1,2; 1,5; 2; 2,5; 3; 4; 5; 6; 8; 10. */
    private static final long[] STEPS_TENTHS = {10, 12, 15, 20, 25, 30, 40, 50, 60, 80, 100};

    private ChartScale() {
    }

    /** Giá trị đỉnh trục ≥ max, dạng bước đẹp × 10^k, để cột cao nhất không chạm nóc. 0 thì trả 1. */
    public static long niceMax(long max) {
        if (max <= 1) {
            return 1;
        }
        long mag = 1;
        while (mag <= max / 10) {
            mag *= 10;
        }
        for (long step : STEPS_TENTHS) {
            long candidate = step * mag / 10;
            if (candidate >= max) {
                return candidate;
            }
        }
        return 10 * mag;
    }

    /** Vị trí giá trị lớn nhất (lần đầu gặp); -1 nếu tất cả bằng 0. */
    public static int highlight(long[] values) {
        int best = -1;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > 0 && (best < 0 || values[i] > values[best])) {
                best = i;
            }
        }
        return best;
    }
}
