package vn.edu.hau.datsan.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Locale;

/** Chữ hiển thị ngày giờ kiểu Việt Nam: "T5, 18/12", "Thứ Năm, 18/12/2026", "17:00–19:00". */
public final class DateText {
    private static final String[] SHORT = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
    private static final String[] LONG = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy",
            "Chủ nhật"};

    private DateText() {
    }

    public static String weekdayShort(DayOfWeek d) {
        return SHORT[d.getValue() - 1];
    }

    public static String weekdayLong(DayOfWeek d) {
        return LONG[d.getValue() - 1];
    }

    /** "Hôm nay", "Ngày mai", "Hôm qua", hoặc "T5, 18/12" (thêm năm nếu khác năm của today). */
    public static String relative(LocalDate d, LocalDate today) {
        if (d.equals(today)) return "Hôm nay";
        if (d.equals(today.plusDays(1))) return "Ngày mai";
        if (d.equals(today.minusDays(1))) return "Hôm qua";
        String base = String.format(Locale.ROOT, "%s, %02d/%02d", weekdayShort(d.getDayOfWeek()),
                d.getDayOfMonth(), d.getMonthValue());
        return d.getYear() == today.getYear() ? base : base + "/" + d.getYear();
    }

    /** "Thứ Năm, 18/12/2026". */
    public static String full(LocalDate d) {
        return String.format(Locale.ROOT, "%s, %02d/%02d/%d", weekdayLong(d.getDayOfWeek()),
                d.getDayOfMonth(), d.getMonthValue(), d.getYear());
    }

    public static String hour(int h) {
        return String.format(Locale.ROOT, "%02d:00", h);
    }

    /** "17:00–19:00" (gạch nối en dash). */
    public static String hourRange(int start, int end) {
        return hour(start) + "–" + hour(end);
    }
}
