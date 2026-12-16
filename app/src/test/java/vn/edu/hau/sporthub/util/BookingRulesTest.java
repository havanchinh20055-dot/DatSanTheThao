package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;
import static vn.edu.hau.sporthub.TestBookings.booking;

import java.util.Arrays;

import org.junit.Test;

import vn.edu.hau.sporthub.data.model.Booking;

public class BookingRulesTest {
    @Test
    public void slotIsPastOnceItStarts() {
        assertTrue(BookingRules.isPast(D, 1020, NOW));  // 17:00 đã bắt đầu
        assertFalse(BookingRules.isPast(D, 1050, NOW)); // 17:30 chưa
        assertFalse(BookingRules.isPast(D.plusDays(1), 0, NOW));
    }

    @Test
    public void bookableWindowIsTodayPlusSixDays() {
        assertEquals(7, BookingRules.bookableDays(D).size());
        assertEquals(D, BookingRules.bookableDays(D).get(0));
        assertTrue(BookingRules.isBookable(D.plusDays(6), 360, 420, 360, 1320, NOW));
        assertFalse(BookingRules.isBookable(D.plusDays(7), 360, 420, 360, 1320, NOW));
        assertFalse(BookingRules.isBookable(D.minusDays(1), 360, 420, 0, 1440, NOW));
    }

    @Test
    public void bookableNeedsSixtyMinutesInsideOpeningHours() {
        assertTrue(BookingRules.isBookable(D, 1380, 1440, 360, 1440, NOW));  // 23:00–24:00, sân đóng 24:00
        assertFalse(BookingRules.isBookable(D, 1080, 1110, 360, 1320, NOW)); // chỉ 30 phút
        assertFalse(BookingRules.isBookable(D, 1290, 1350, 360, 1320, NOW)); // quá giờ đóng cửa
        assertFalse(BookingRules.isBookable(D, 1020, 1080, 360, 1320, NOW)); // ô đầu đã qua
        assertFalse(BookingRules.isBookable(D, 1095, 1155, 360, 1320, NOW)); // không phải bội số 30
        assertFalse(BookingRules.isBookable(D.plusDays(1), 300, 420, 360, 1320, NOW)); // trước giờ mở cửa
    }

    @Test
    public void cancelNeedsMoreThanOneHour() {
        // 17:10: 18:00 còn 50 phút → không; 18:30 còn 80 phút → được
        assertFalse(BookingRules.canCancel(booking(D, 1080, 1140, "BOOKED"), NOW));
        assertTrue(BookingRules.canCancel(booking(D, 1110, 1170, "BOOKED"), NOW));
        assertFalse(BookingRules.canCancel(booking(D, 1200, 1260, "CHECKED_IN"), NOW));
        assertFalse(BookingRules.canCancel(booking(D, 1200, 1260, "CANCELLED"), NOW));
    }

    @Test
    public void cancelExactlyOneHourBeforeIsRefused() {
        assertFalse(BookingRules.canCancel(booking(D, 1090, 1150, "BOOKED"), NOW)); // 18:10 − 60 = 17:10 = NOW
        assertTrue(BookingRules.canCancel(booking(D, 1091, 1151, "BOOKED"), NOW));
    }

    @Test
    public void hasEndedAtEndMinute() {
        assertTrue(BookingRules.hasEnded(booking(D, 960, 1030, "BOOKED"), NOW));
        assertFalse(BookingRules.hasEnded(booking(D, 1000, 1060, "BOOKED"), NOW));
    }

    @Test
    public void priceRoundsToDong() {
        assertEquals(375_000, BookingRules.totalPrice(250_000, 90));
        assertEquals(116_667, BookingRules.totalPrice(100_000, 70));
        assertEquals(500_000, BookingRules.totalPrice(500_000, 60));
    }

    @Test
    public void slotIdsCoverHalfOpenRange() {
        assertEquals(Arrays.asList(1080, 1110, 1140), BookingRules.slotMinutes(1080, 1170));
        assertEquals("c1_2026-12-18_1080", BookingRules.slotId("c1", "2026-12-18", 1080));
    }

    @Test
    public void endAtMidnightMeansNextDay() {
        assertEquals(D.plusDays(1).atStartOfDay(), BookingRules.at(D, 1440));
    }

    @Test
    public void checkInWindowOpensFifteenMinutesEarlyUntilEnd() {
        Booking b = booking(D, 1050, 1110, "BOOKED"); // 17:30–18:30
        assertTrue(BookingRules.canCheckIn(b, D.atTime(17, 15)));
        assertFalse(BookingRules.canCheckIn(b, D.atTime(17, 14)));
        assertTrue(BookingRules.canCheckIn(b, D.atTime(18, 29)));
        assertFalse(BookingRules.canCheckIn(b, D.atTime(18, 30)));
        assertEquals(D.atTime(17, 15), BookingRules.checkInOpensAt(b));
    }

    @Test
    public void checkInNeedsBookedStatusAndThatDay() {
        assertFalse(BookingRules.canCheckIn(booking(D, 1050, 1110, "CHECKED_IN"), D.atTime(17, 15)));
        assertFalse(BookingRules.canCheckIn(booking(D.minusDays(1), 1050, 1110, "BOOKED"), D.atTime(17, 15)));
    }
}
