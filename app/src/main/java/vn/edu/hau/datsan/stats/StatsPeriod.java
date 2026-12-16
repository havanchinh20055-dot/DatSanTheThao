package vn.edu.hau.datsan.stats;

import java.time.LocalDate;

/**
 * Kỳ thống kê. Tuần = 7 ngày gần nhất so với 7 ngày trước đó; Tháng = từ mùng 1 đến hôm nay so với
 * cùng khoảng ngày của tháng trước; Năm = từ 1/1 đến hôm nay so với cùng khoảng của năm trước.
 */
public final class StatsPeriod {
    public enum Kind { WEEK, MONTH, YEAR }

    private StatsPeriod() {
    }

    public static DateRange current(Kind k, LocalDate today) {
        switch (k) {
            case WEEK:
                return new DateRange(today.minusDays(6), today);
            case MONTH:
                return new DateRange(today.withDayOfMonth(1), today);
            default:
                return new DateRange(today.withDayOfYear(1), today);
        }
    }

    public static DateRange previous(Kind k, LocalDate today) {
        switch (k) {
            case WEEK:
                return new DateRange(today.minusDays(13), today.minusDays(7));
            case MONTH: {
                LocalDate end = today.minusMonths(1);
                return new DateRange(end.withDayOfMonth(1), end);
            }
            default: {
                LocalDate end = today.minusYears(1);
                return new DateRange(end.withDayOfYear(1), end);
            }
        }
    }

    /** Phần trăm thay đổi, làm tròn; null khi kỳ trước bằng 0 (hiển thị "—"). */
    public static Integer percentChange(long current, long previous) {
        if (previous == 0) {
            return null;
        }
        return (int) Math.round((current - previous) * 100.0 / previous);
    }
}
