package vn.edu.hau.datsan.stats;

import java.time.LocalDate;
import java.util.Locale;

import vn.edu.hau.datsan.util.DateText;

/** Chữ và nhãn cho màn Thống kê / Tổng quan của chủ sân. Không phụ thuộc Android. */
public final class StatsFormat {
    private static final double[] STEPS = {1, 1.2, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10};

    private StatsFormat() {
    }

    /** Nhãn trục ngang khớp với {@code StatsRepository.revenueSeries}: tuần = thứ, tháng = ngày (1, 5, 10…), năm = T1…T12. */
    public static String[] labels(StatsPeriod.Kind k, LocalDate today) {
        switch (k) {
            case WEEK: {
                String[] out = new String[7];
                for (int i = 0; i < 7; i++) out[i] = DateText.weekdayShort(today.minusDays(6 - i).getDayOfWeek());
                return out;
            }
            case MONTH: {
                String[] out = new String[today.lengthOfMonth()];
                for (int i = 0; i < out.length; i++) {
                    int d = i + 1;
                    out[i] = d == 1 || d % 5 == 0 ? String.valueOf(d) : "";
                }
                return out;
            }
            default: {
                String[] out = new String[12];
                for (int i = 0; i < 12; i++) out[i] = "T" + (i + 1);
                return out;
            }
        }
    }

    /** Vị trí giá trị lớn nhất (lần đầu gặp); -1 nếu tất cả bằng 0. */
    public static int highlight(long[] values) {
        int best = -1;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > 0 && (best < 0 || values[i] > values[best])) best = i;
        }
        return best;
    }

    public static String title(StatsPeriod.Kind k, LocalDate today) {
        switch (k) {
            case WEEK:
                return "7 ngày qua";
            case MONTH:
                return String.format(Locale.ROOT, "Tháng %d/%d", today.getMonthValue(), today.getYear());
            default:
                return "Năm " + today.getYear();
        }
    }

    /** Kỳ trước để so sánh, khớp {@link StatsPeriod#previous}. */
    public static String comparedTo(StatsPeriod.Kind k, LocalDate today) {
        switch (k) {
            case WEEK:
                return "so với 7 ngày trước đó";
            case MONTH: {
                LocalDate p = today.minusMonths(1);
                return p.getYear() == today.getYear()
                        ? "so với cùng kỳ tháng " + p.getMonthValue()
                        : String.format(Locale.ROOT, "so với cùng kỳ tháng %d/%d", p.getMonthValue(), p.getYear());
            }
            default:
                return "so với cùng kỳ năm " + (today.getYear() - 1);
        }
    }

    /** "so với thứ Tư tuần trước". */
    public static String vsLastWeekDay(LocalDate today) {
        String w = DateText.weekdayLong(today.getDayOfWeek());
        return "so với " + Character.toLowerCase(w.charAt(0)) + w.substring(1) + " tuần trước";
    }

    /** "▲ 12%", "▼ 5%", "0%", hoặc "—" khi không so được. */
    public static String percent(Integer p) {
        if (p == null) return "—";
        if (p > 0) return "▲ " + p + "%";
        if (p < 0) return "▼ " + (-p) + "%";
        return "0%";
    }

    /** Làm tròn lên mức trục dễ đọc (1; 1,2; 1,5; 2; 2,5; 3; 4; 5; 6; 8 × 10^k). Trả 1 khi max ≤ 0. */
    public static long niceMax(long max) {
        if (max <= 0) return 1;
        long pow = 1;
        while (pow * 10 <= max) pow *= 10;
        for (double s : STEPS) {
            long v = Math.round(s * pow);
            if (v >= max) return v;
        }
        return pow * 10;
    }

    /** Tỉ lệ 0..1 thành "68%". */
    public static String rate(double r) {
        return Math.round(r * 100) + "%";
    }
}
