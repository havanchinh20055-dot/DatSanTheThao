package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;
import static vn.edu.hau.sporthub.TestBookings.D;

import java.time.LocalDate;

import org.junit.Test;

public class DateTextTest {
    @Test
    public void isoRoundTrip() {
        assertEquals("2026-01-05", DateText.iso(LocalDate.of(2026, 1, 5)));
        assertEquals(LocalDate.of(2026, 1, 5), DateText.parseIso("2026-01-05"));
        assertEquals("05/01", DateText.dayMonth(LocalDate.of(2026, 1, 5)));
        assertEquals("05/01/2026", DateText.dayMonthYear(LocalDate.of(2026, 1, 5)));
    }

    @Test
    public void relativeDays() {
        assertEquals(DateText.Relative.TODAY, DateText.relative(D, D));
        assertEquals(DateText.Relative.TOMORROW, DateText.relative(D.plusDays(1), D));
        assertEquals(DateText.Relative.YESTERDAY, DateText.relative(D.minusDays(1), D));
        assertEquals(DateText.Relative.OTHER, DateText.relative(D.plusDays(2), D));
    }
}
