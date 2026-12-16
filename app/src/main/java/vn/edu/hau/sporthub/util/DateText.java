package vn.edu.hau.sporthub.util;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Chữ ngày tháng không phụ thuộc ngôn ngữ. Tên thứ ("T6", "Thứ Sáu") nằm trong strings.xml
 * (string-array weekdays_short / weekdays_long) để có bản tiếng Anh.
 */
public final class DateText {
    public enum Relative { TODAY, TOMORROW, YESTERDAY, OTHER }

    private DateText() {
    }

    /** "2026-12-18": dạng lưu trong trường date của bookings và slots. */
    public static String iso(LocalDate d) {
        return d.toString();
    }

    public static LocalDate parseIso(String s) {
        return LocalDate.parse(s);
    }

    /** "18/12". */
    public static String dayMonth(LocalDate d) {
        return String.format(Locale.ROOT, "%02d/%02d", d.getDayOfMonth(), d.getMonthValue());
    }

    /** "18/12/2026". */
    public static String dayMonthYear(LocalDate d) {
        return dayMonth(d) + "/" + d.getYear();
    }

    public static Relative relative(LocalDate d, LocalDate today) {
        if (d.equals(today)) {
            return Relative.TODAY;
        }
        if (d.equals(today.plusDays(1))) {
            return Relative.TOMORROW;
        }
        if (d.equals(today.minusDays(1))) {
            return Relative.YESTERDAY;
        }
        return Relative.OTHER;
    }
}
