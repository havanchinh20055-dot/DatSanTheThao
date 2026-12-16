package vn.edu.hau.datsan.util;

import static org.junit.Assert.*;
import static vn.edu.hau.datsan.util.TimeRules.CheckInState.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

import org.junit.Test;

public class TimeRulesTest {
    private final LocalDate d = LocalDate.of(2026, 12, 15);

    private LocalDateTime at(int h, int m) {
        return d.atTime(h, m);
    }

    @Test
    public void slotIsPastFromItsStartMinute() {
        assertFalse(TimeRules.isSlotPast(d, 17, at(16, 59)));
        assertTrue(TimeRules.isSlotPast(d, 17, at(17, 0)));
        assertFalse(TimeRules.isSlotPast(d.plusDays(1), 6, at(23, 59)));
    }

    @Test
    public void cancelOnlyWhenMoreThanTwoHoursBefore() {
        assertTrue(TimeRules.canCancel(d, 17, at(14, 59)));
        assertFalse(TimeRules.canCancel(d, 17, at(15, 0)));
    }

    @Test
    public void checkInWindowOpens15MinutesEarlyUntilEnd() {
        assertEquals(TOO_EARLY, TimeRules.checkInState(d, 17, 19, at(16, 44)));
        assertEquals(OPEN, TimeRules.checkInState(d, 17, 19, at(16, 45)));
        assertEquals(OPEN, TimeRules.checkInState(d, 17, 19, at(18, 59)));
        assertEquals(ENDED, TimeRules.checkInState(d, 17, 19, at(19, 0)));
        assertEquals(OPEN, TimeRules.checkInState(d, 22, 23, at(22, 30)));
        assertEquals(at(16, 45), TimeRules.checkInOpensAt(d, 17));
    }

    @Test
    public void contiguousHoursInAnyOrder() {
        assertTrue(TimeRules.isContiguous(Arrays.asList(17, 18, 19)));
        assertFalse(TimeRules.isContiguous(Arrays.asList(17, 19)));
        assertTrue(TimeRules.isContiguous(Arrays.asList(19, 17, 18)));
        assertFalse(TimeRules.isContiguous(Arrays.asList()));
    }

    @Test
    public void overlapsUsesHalfOpenRanges() {
        assertTrue(TimeRules.overlaps(17, 19, 18, 20));
        assertFalse(TimeRules.overlaps(17, 19, 19, 20));
        assertTrue(TimeRules.overlaps(17, 20, 18, 19));
        assertFalse(TimeRules.overlaps(6, 7, 22, 23));
    }

    @Test
    public void hasEndedAtEndHour() {
        assertFalse(TimeRules.hasEnded(d, 19, at(18, 59)));
        assertTrue(TimeRules.hasEnded(d, 19, at(19, 0)));
    }

    @Test
    public void isBookable_futureSlotTodayAndWithinSevenDays() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 17, 58);
        assertTrue(TimeRules.isBookable(LocalDate.of(2026, 12, 16), 18, now));
        assertTrue(TimeRules.isBookable(LocalDate.of(2026, 12, 22), 6, now));
    }

    @Test
    public void isBookable_rejectsStartedPastAndTooFarSlots() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 21, 0);
        assertFalse(TimeRules.isBookable(LocalDate.of(2026, 12, 16), 18, now));
        assertFalse(TimeRules.isBookable(LocalDate.of(2026, 12, 16), 21, now));
        assertFalse(TimeRules.isBookable(LocalDate.of(2026, 12, 15), 22, now));
        assertFalse(TimeRules.isBookable(LocalDate.of(2026, 12, 23), 8, now));
    }
}
