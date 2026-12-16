package vn.edu.hau.sporthub.ui.owner;

import static org.junit.Assert.assertEquals;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.util.Arrays;

import org.junit.Test;

import vn.edu.hau.sporthub.TestBookings;
import vn.edu.hau.sporthub.data.model.Booking;

public class TodayScheduleTest {
    private static Booking at(String courtId, String name, int start, String status) {
        Booking b = TestBookings.booking(D, start, start + 60, status);
        b.id = courtId + start;
        b.courtId = courtId;
        b.courtName = name;
        return b;
    }

    @Test
    public void groupsByCourtSortedAndDropsCancelled() {
        Booking b2 = at("cB", "Sân B", 1080, "BOOKED");
        Booking b1 = at("cB", "Sân B", 960, "CHECKED_IN");
        Booking a1 = at("cA", "Ân A", 1200, "BOOKED");
        Booking cancelled = at("cA", "Ân A", 600, "CANCELLED");

        TodaySchedule s = TodaySchedule.build(Arrays.asList(b2, cancelled, b1, a1), NOW);

        assertEquals(2, s.sections.size());
        assertEquals("Ân A", s.sections.get(0).courtName);
        assertEquals(Arrays.asList(a1), s.sections.get(0).bookings);
        assertEquals("Sân B", s.sections.get(1).courtName);
        assertEquals(Arrays.asList(b1, b2), s.sections.get(1).bookings);
        assertEquals(3, s.total);
        assertEquals(1, s.checkedIn);
    }
}
