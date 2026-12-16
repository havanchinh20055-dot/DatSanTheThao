package vn.edu.hau.datsan.util;

/** Tính tiền sân: khung giờ bắt đầu từ 17h đến 21h tính giá cao điểm. */
public final class PriceCalculator {
    public static final int PEAK_START = 17;
    public static final int PEAK_LAST_START = 21;

    private PriceCalculator() {
    }

    public static boolean isPeakHour(int startHour) {
        return startHour >= PEAK_START && startHour <= PEAK_LAST_START;
    }

    public static int priceForHour(int startHour, int normal, int peak) {
        return isPeakHour(startHour) ? peak : normal;
    }

    /** Tổng tiền cho các giờ [startHour, endHour). */
    public static int totalPrice(int startHour, int endHour, int normal, int peak) {
        int total = 0;
        for (int h = startHour; h < endHour; h++) {
            total += priceForHour(h, normal, peak);
        }
        return total;
    }
}
