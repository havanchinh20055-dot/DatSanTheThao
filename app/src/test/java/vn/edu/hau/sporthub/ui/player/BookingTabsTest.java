package vn.edu.hau.sporthub.ui.player;

import static org.junit.Assert.assertEquals;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;
import static vn.edu.hau.sporthub.TestBookings.booking;

import java.util.Arrays;

import org.junit.Test;

import vn.edu.hau.sporthub.data.model.Booking;

public class BookingTabsTest {
    @Test
    public void splitsUpcomingAndPast() {
        Booking soon = booking(D, 1200, 1260, "BOOKED");
        Booking later = booking(D.plusDays(2), 600, 660, "BOOKED");
        Booking noShow = booking(D, 900, 960, "BOOKED");
        Booking done = booking(D.minusDays(1), 600, 660, "CHECKED_IN");
        Booking cancelled = booking(D.plusDays(1), 600, 660, "CANCELLED");

        BookingTabs t = BookingTabs.split(Arrays.asList(later, done, noShow, cancelled, soon), NOW);

        assertEquals(Arrays.asList(soon, later), t.upcoming);
        assertEquals(Arrays.asList(cancelled, noShow, done), t.past);
        assertEquals(Booking.Display.NO_SHOW, noShow.display(NOW));
        assertEquals(Booking.Display.UPCOMING, soon.display(NOW));
        assertEquals(Booking.Display.CHECKED_IN, done.display(NOW));
        assertEquals(Booking.Display.CANCELLED, cancelled.display(NOW));
    }

    @Test
    public void bookingInProgressIsStillUpcoming() {
        Booking playing = booking(D, 1020, 1080, "BOOKED"); // 17:00–18:00, đang 17:10
        assertEquals(Booking.Display.UPCOMING, playing.display(NOW));
    }
}
