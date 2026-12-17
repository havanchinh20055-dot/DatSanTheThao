package vn.edu.hau.sporthub.ui.owner;

import static org.junit.Assert.assertEquals;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

import vn.edu.hau.sporthub.TestBookings;
import vn.edu.hau.sporthub.data.model.Booking;

public class OwnerStatsTest {
    private static Booking b(LocalDate date, int start, String status, long total) {
        Booking x = TestBookings.booking(date, start, start + 60, status);
        x.totalPrice = total;
        return x;
    }

    @Test
    public void sevenDaysIncludeToday() {
        OwnerStats s = OwnerStats.compute(Collections.emptyList(), NOW);
        assertEquals(7, s.days.length);
        assertEquals(D.minusDays(6), s.days[0]);
        assertEquals(D, s.days[6]);
    }

    @Test
    public void revenueCountsOnlyCheckedIn() {
        OwnerStats s = OwnerStats.compute(Arrays.asList(
                b(D.minusDays(1), 600, "CHECKED_IN", 200000),
                b(D.minusDays(1), 900, "BOOKED", 100000)), NOW);
        assertEquals(200000, s.revenue[5]);
        assertEquals(200000, s.totalRevenue);
        assertEquals(2, s.bookings[5]);
        assertEquals(1, s.checkedIn);
        assertEquals(1, s.noShow);
        assertEquals(50, s.ratePercent);
    }

    @Test
    public void cancelledCountsNowhere() {
        OwnerStats s = OwnerStats.compute(Collections.singletonList(
                b(D.minusDays(2), 600, "CANCELLED", 300000)), NOW);
        assertEquals(0, s.bookings[4]);
        assertEquals(0, s.totalBookings);
        assertEquals(0, s.totalRevenue);
        assertEquals(-1, s.ratePercent);
    }

    @Test
    public void windowEdges() {
        OwnerStats s = OwnerStats.compute(Arrays.asList(
                b(D.minusDays(6), 600, "CHECKED_IN", 100000),
                b(D.minusDays(7), 600, "CHECKED_IN", 999000),
                b(D.plusDays(1), 600, "BOOKED", 50000)), NOW);
        assertEquals(1, s.bookings[0]);
        assertEquals(1, s.totalBookings);
        assertEquals(100000, s.totalRevenue);
    }

    @Test
    public void todayNotEndedCountsAsBookingOnly() {
        OwnerStats s = OwnerStats.compute(Collections.singletonList(
                b(D, 1080, "BOOKED", 100000)), NOW);
        assertEquals(1, s.bookings[6]);
        assertEquals(0, s.noShow);
        assertEquals(-1, s.ratePercent);
    }

    @Test
    public void rateRounds() {
        OwnerStats s = OwnerStats.compute(Arrays.asList(
                b(D.minusDays(1), 600, "CHECKED_IN", 1),
                b(D.minusDays(2), 600, "CHECKED_IN", 1),
                b(D.minusDays(3), 600, "BOOKED", 1)), NOW);
        assertEquals(67, s.ratePercent);
    }
}
