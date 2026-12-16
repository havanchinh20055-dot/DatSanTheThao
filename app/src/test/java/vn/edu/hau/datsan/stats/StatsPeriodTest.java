package vn.edu.hau.datsan.stats;

import static org.junit.Assert.*;
import static vn.edu.hau.datsan.stats.StatsPeriod.Kind.*;

import java.time.LocalDate;

import org.junit.Test;

public class StatsPeriodTest {

    @Test
    public void weekIsLastSevenDaysAndThePreviousSeven() {
        LocalDate today = LocalDate.of(2026, 12, 15);
        assertEquals(new DateRange(LocalDate.of(2026, 12, 9), today), StatsPeriod.current(WEEK, today));
        assertEquals(new DateRange(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 8)),
                StatsPeriod.previous(WEEK, today));
        assertEquals(7, StatsPeriod.current(WEEK, today).days());
    }

    @Test
    public void monthComparesSameDayRangeOfPreviousMonth() {
        LocalDate today = LocalDate.of(2026, 12, 15);
        assertEquals(new DateRange(LocalDate.of(2026, 12, 1), today), StatsPeriod.current(MONTH, today));
        assertEquals(new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15)),
                StatsPeriod.previous(MONTH, today));
        DateRange m = StatsPeriod.previous(MONTH, LocalDate.of(2026, 3, 31));
        assertEquals(LocalDate.of(2026, 2, 1), m.start);
        assertEquals(LocalDate.of(2026, 2, 28), m.end);
    }

    @Test
    public void yearComparesSameRangeOfLastYear() {
        assertEquals(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 15)),
                StatsPeriod.current(YEAR, LocalDate.of(2026, 12, 15)));
        assertEquals(LocalDate.of(2027, 2, 28), StatsPeriod.previous(YEAR, LocalDate.of(2028, 2, 29)).end);
        assertEquals(LocalDate.of(2027, 1, 1), StatsPeriod.previous(YEAR, LocalDate.of(2028, 2, 29)).start);
    }

    @Test
    public void percentChangeIsNullWithoutPreviousValue() {
        assertNull(StatsPeriod.percentChange(500, 0));
        assertEquals(Integer.valueOf(-50), StatsPeriod.percentChange(50, 100));
        assertEquals(Integer.valueOf(12), StatsPeriod.percentChange(112, 100));
        assertEquals(Integer.valueOf(0), StatsPeriod.percentChange(100, 100));
    }
}
