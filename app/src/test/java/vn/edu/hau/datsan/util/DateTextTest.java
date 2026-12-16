package vn.edu.hau.datsan.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;

public class DateTextTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15); // Thứ Ba

    @Test
    public void weekdayShortUsesVietnameseNames() {
        assertEquals("T2", DateText.weekdayShort(DayOfWeek.MONDAY));
        assertEquals("T7", DateText.weekdayShort(DayOfWeek.SATURDAY));
        assertEquals("CN", DateText.weekdayShort(DayOfWeek.SUNDAY));
    }

    @Test
    public void weekdayLong() {
        assertEquals("Thứ Ba", DateText.weekdayLong(DayOfWeek.TUESDAY));
        assertEquals("Chủ nhật", DateText.weekdayLong(DayOfWeek.SUNDAY));
    }

    @Test
    public void relativeDayNamesTodayAndTomorrow() {
        assertEquals("Hôm nay", DateText.relative(TODAY, TODAY));
        assertEquals("Ngày mai", DateText.relative(TODAY.plusDays(1), TODAY));
        assertEquals("T5, 17/12", DateText.relative(TODAY.plusDays(2), TODAY));
        assertEquals("Hôm qua", DateText.relative(TODAY.minusDays(1), TODAY));
        assertEquals("CN, 13/12", DateText.relative(TODAY.minusDays(2), TODAY));
    }

    @Test
    public void relativeAddsYearWhenDifferent() {
        assertEquals("T6, 01/01/2027", DateText.relative(LocalDate.of(2027, 1, 1), TODAY));
    }

    @Test
    public void fullDate() {
        assertEquals("Thứ Năm, 17/12/2026", DateText.full(TODAY.plusDays(2)));
    }

    @Test
    public void hourRange() {
        assertEquals("17:00–19:00", DateText.hourRange(17, 19));
        assertEquals("06:00–07:00", DateText.hourRange(6, 7));
    }

    @Test
    public void hour() {
        assertEquals("09:00", DateText.hour(9));
    }
}
