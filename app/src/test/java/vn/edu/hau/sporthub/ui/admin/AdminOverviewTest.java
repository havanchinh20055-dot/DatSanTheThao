package vn.edu.hau.sporthub.ui.admin;

import static org.junit.Assert.assertEquals;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

import vn.edu.hau.sporthub.TestBookings;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;

public class AdminOverviewTest {
    private static Booking b(java.time.LocalDate date, String status, long total) {
        Booking x = TestBookings.booking(date, 600, 660, status);
        x.totalPrice = total;
        return x;
    }

    @Test
    public void countsTodayWithoutCancelledAndSumsCheckedInRevenue() {
        User pending = new User("Chủ", "o@x.vn", "0912345678", Role.OWNER);
        pending.ownerStatus = "PENDING";
        AdminOverview o = AdminOverview.compute(
                Arrays.asList(pending, new User("Khách", "p@x.vn", "0912345678", Role.PLAYER),
                        new User("Admin", "a@x.vn", "0912345678", Role.ADMIN)),
                5,
                Arrays.asList(
                        b(D, "BOOKED", 100000),
                        b(D, "CHECKED_IN", 200000),
                        b(D, "CANCELLED", 300000),
                        b(D.minusDays(1), "CHECKED_IN", 150000)),
                NOW);
        assertEquals(2, o.users);
        assertEquals(1, o.pendingOwners);
        assertEquals(5, o.visibleCourts);
        assertEquals(2, o.bookingsToday);
        assertEquals(200000, o.week.revenue[6]);
        assertEquals(350000, o.week.totalRevenue);
    }

    @Test
    public void emptySystem() {
        AdminOverview o = AdminOverview.compute(Collections.emptyList(), 0, Collections.emptyList(), NOW);
        assertEquals(0, o.users);
        assertEquals(0, o.bookingsToday);
        assertEquals(0, o.week.totalRevenue);
    }
}
