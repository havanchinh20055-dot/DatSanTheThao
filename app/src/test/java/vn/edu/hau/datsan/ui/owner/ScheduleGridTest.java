package vn.edu.hau.datsan.ui.owner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingStatus;

public class ScheduleGridTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 15);

    private static Booking b(int start, int end, BookingStatus st) {
        Booking b = new Booking();
        b.date = DAY;
        b.startHour = start;
        b.endHour = end;
        b.status = st;
        return b;
    }

    @Test
    public void emptyDay_isOneEmptySegmentPerOpenHour() {
        List<ScheduleGrid.Segment> col = ScheduleGrid.column(Collections.emptyList(), 6, 23);
        assertEquals(17, col.size());
        for (int i = 0; i < col.size(); i++) {
            assertEquals(6 + i, col.get(i).start);
            assertEquals(7 + i, col.get(i).end);
            assertNull(col.get(i).booking);
        }
    }

    @Test
    public void multiHourBooking_isOneMergedSegment() {
        Booking two = b(17, 19, BookingStatus.BOOKED);
        List<ScheduleGrid.Segment> col = ScheduleGrid.column(Collections.singletonList(two), 6, 23);
        assertEquals(17 - 1, col.size());
        ScheduleGrid.Segment s = col.get(11);
        assertEquals(17, s.start);
        assertEquals(19, s.end);
        assertSame(two, s.booking);
        assertEquals(19, col.get(12).start);
        assertNull(col.get(12).booking);
    }

    @Test
    public void adjacentBookings_stayAsSeparateSegments_inHourOrder() {
        Booking late = b(9, 10, BookingStatus.CHECKED_IN);
        Booking early = b(8, 9, BookingStatus.BOOKED);
        List<ScheduleGrid.Segment> col = ScheduleGrid.column(new ArrayList<>(Arrays.asList(late, early)), 6, 23);
        assertSame(early, col.get(2).booking);
        assertSame(late, col.get(3).booking);
        assertEquals(17, col.size());
    }

    @Test
    public void bookingOutsideOpeningHours_isClampedToGrid() {
        Booking night = b(22, 24, BookingStatus.BOOKED);
        List<ScheduleGrid.Segment> col = ScheduleGrid.column(Collections.singletonList(night), 6, 23);
        ScheduleGrid.Segment last = col.get(col.size() - 1);
        assertEquals(22, last.start);
        assertEquals(23, last.end);
        assertSame(night, last.booking);
    }

    @Test
    public void bookingEntirelyOutsideGrid_isIgnored() {
        Booking midnight = b(0, 1, BookingStatus.BOOKED);
        assertEquals(17, ScheduleGrid.column(Collections.singletonList(midnight), 6, 23).size());
    }

    @Test
    public void status_checkedIn_isArrived() {
        assertEquals(ScheduleGrid.CellStatus.ARRIVED,
                ScheduleGrid.status(b(8, 9, BookingStatus.CHECKED_IN), LocalDateTime.of(DAY, java.time.LocalTime.of(8, 30))));
    }

    @Test
    public void status_bookedAndEnded_isAbsent() {
        assertEquals(ScheduleGrid.CellStatus.ABSENT,
                ScheduleGrid.status(b(8, 9, BookingStatus.BOOKED), LocalDateTime.of(DAY, java.time.LocalTime.of(9, 0))));
    }

    @Test
    public void status_bookedNotEnded_isWaiting() {
        assertEquals(ScheduleGrid.CellStatus.WAITING,
                ScheduleGrid.status(b(8, 9, BookingStatus.BOOKED), LocalDateTime.of(DAY, java.time.LocalTime.of(8, 59))));
    }

    @Test
    public void givenName_isLastWordOfFullName() {
        assertEquals("Chính", ScheduleGrid.givenName("Hà Văn Chính"));
        assertEquals("An", ScheduleGrid.givenName("  An  "));
        assertEquals("", ScheduleGrid.givenName(null));
    }

    @Test
    public void splitName_venueAndCourt() {
        String[] p = ScheduleGrid.splitCourtName("Sân bóng Hoàng Mai · Sân 1");
        assertEquals("Sân bóng Hoàng Mai", p[0]);
        assertEquals("Sân 1", p[1]);
    }

    @Test
    public void splitName_withoutSeparator_hasNoVenue() {
        String[] p = ScheduleGrid.splitCourtName("Pickleball Hồ Tây");
        assertNull(p[0]);
        assertEquals("Pickleball Hồ Tây", p[1]);
    }

    @Test
    public void splitName_usesLastSeparator() {
        String[] p = ScheduleGrid.splitCourtName("A · B · Sân 3");
        assertEquals("A · B", p[0]);
        assertEquals("Sân 3", p[1]);
    }
}
