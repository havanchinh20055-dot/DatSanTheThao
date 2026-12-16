package vn.edu.hau.datsan.stats;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDate;

public class StatsFormatTest {
    private static final LocalDate WED = LocalDate.of(2026, 12, 16);

    @Test
    public void weekLabels_areLastSevenWeekdaysEndingToday() {
        assertArrayEquals(new String[]{"T5", "T6", "T7", "CN", "T2", "T3", "T4"},
                StatsFormat.labels(StatsPeriod.Kind.WEEK, WED));
    }

    @Test
    public void monthLabels_showFirstAndEveryFifthDay() {
        String[] l = StatsFormat.labels(StatsPeriod.Kind.MONTH, WED);
        assertEquals(31, l.length);
        assertEquals("1", l[0]);
        assertEquals("", l[1]);
        assertEquals("5", l[4]);
        assertEquals("30", l[29]);
        assertEquals("", l[30]);
    }

    @Test
    public void yearLabels_areMonths() {
        String[] l = StatsFormat.labels(StatsPeriod.Kind.YEAR, WED);
        assertEquals(12, l.length);
        assertEquals("T1", l[0]);
        assertEquals("T12", l[11]);
    }

    @Test
    public void highlight_isFirstMaximum_orMinusOneWhenAllZero() {
        assertEquals(2, StatsFormat.highlight(new long[]{5, 9, 12, 12, 0}));
        assertEquals(-1, StatsFormat.highlight(new long[]{0, 0, 0}));
    }

    @Test
    public void titles_perPeriod() {
        assertEquals("7 ngày qua", StatsFormat.title(StatsPeriod.Kind.WEEK, WED));
        assertEquals("Tháng 12/2026", StatsFormat.title(StatsPeriod.Kind.MONTH, WED));
        assertEquals("Năm 2026", StatsFormat.title(StatsPeriod.Kind.YEAR, WED));
    }

    @Test
    public void comparedTo_namesThePreviousPeriod() {
        assertEquals("so với 7 ngày trước đó", StatsFormat.comparedTo(StatsPeriod.Kind.WEEK, WED));
        assertEquals("so với cùng kỳ tháng 11", StatsFormat.comparedTo(StatsPeriod.Kind.MONTH, WED));
        assertEquals("so với cùng kỳ tháng 12/2025",
                StatsFormat.comparedTo(StatsPeriod.Kind.MONTH, LocalDate.of(2026, 1, 9)));
        assertEquals("so với cùng kỳ năm 2025", StatsFormat.comparedTo(StatsPeriod.Kind.YEAR, WED));
    }

    @Test
    public void vsLastWeekDay_usesLowercaseWeekday() {
        assertEquals("so với thứ Tư tuần trước", StatsFormat.vsLastWeekDay(WED));
        assertEquals("so với chủ nhật tuần trước", StatsFormat.vsLastWeekDay(LocalDate.of(2026, 12, 20)));
    }

    @Test
    public void percent_hasArrowOrDash() {
        assertEquals("▲ 12%", StatsFormat.percent(12));
        assertEquals("▼ 5%", StatsFormat.percent(-5));
        assertEquals("0%", StatsFormat.percent(0));
        assertEquals("—", StatsFormat.percent(null));
    }

    @Test
    public void niceMax_roundsUpToFriendlyStep() {
        assertEquals(2_500_000, StatsFormat.niceMax(2_350_000));
        assertEquals(1_000_000, StatsFormat.niceMax(950_000));
        assertEquals(20_000_000, StatsFormat.niceMax(18_200_000));
        assertEquals(500_000, StatsFormat.niceMax(500_000));
        assertEquals(1, StatsFormat.niceMax(0));
        assertEquals(3_000_000, StatsFormat.niceMax(2_600_000));
        assertEquals(1_200_000, StatsFormat.niceMax(1_100_000));
    }

    @Test
    public void rate_isRoundedPercent() {
        assertEquals("68%", StatsFormat.rate(0.684));
        assertEquals("0%", StatsFormat.rate(0));
        assertEquals("100%", StatsFormat.rate(1.0));
    }
}
