package vn.edu.hau.sporthub.ui.scan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import vn.edu.hau.sporthub.TestBookings;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.ui.scan.CheckInResolver.Kind;
import vn.edu.hau.sporthub.ui.scan.CheckInResolver.Result;

public class CheckInResolverTest {
    private static Booking at(String court, java.time.LocalDate date, int start, int end, String status) {
        Booking b = TestBookings.booking(date, start, end, status);
        b.id = court + "-" + date + "-" + start;
        b.courtId = court;
        b.courtName = "Sân " + court;
        return b;
    }

    @Test
    public void unknownCourtIsInvalid() {
        List<Booking> mine = Collections.singletonList(at("c1", D, 1020, 1080, "BOOKED"));
        assertEquals(Kind.INVALID, CheckInResolver.resolve("c1", false, mine, NOW).kind);
        assertEquals(Kind.INVALID, CheckInResolver.resolve(null, true, mine, NOW).kind);
    }

    @Test
    public void successPicksEarliestValid() {
        Booking late = at("c1", D, 1050, 1110, "BOOKED");
        Booking early = at("c1", D, 1020, 1080, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Arrays.asList(late, early), NOW);
        assertEquals(Kind.SUCCESS, r.kind);
        assertSame(early, r.booking);
    }

    @Test
    public void tooEarlyGivesOpeningTime() {
        Booking b = at("c1", D, 1140, 1200, "BOOKED"); // 19:00, mở check-in 18:00
        Result r = CheckInResolver.resolve("c1", true, Collections.singletonList(b), NOW);
        assertEquals(Kind.TOO_EARLY, r.kind);
        assertSame(b, r.booking);
        assertEquals(D.atTime(18, 0), r.opensAt);
    }

    @Test
    public void oneHourBeforeStartCanCheckIn() {
        Booking b = at("c1", D, 1080, 1140, "BOOKED"); // 18:00, lúc 17:10 đã mở check-in
        assertEquals(Kind.SUCCESS, CheckInResolver.resolve("c1", true, Collections.singletonList(b), NOW).kind);
    }

    @Test
    public void wrongCourtWhenValidBookingElsewhere() {
        Booking other = at("c2", D, 1020, 1080, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Collections.singletonList(other), NOW);
        assertEquals(Kind.WRONG_COURT, r.kind);
        assertSame(other, r.booking);
    }

    @Test
    public void noneWhenNothingToday() {
        Booking yesterday = at("c1", D.minusDays(1), 1020, 1080, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Collections.singletonList(yesterday), NOW);
        assertEquals(Kind.NONE, r.kind);
        assertNull(r.booking);
    }

    @Test
    public void cancelledIsIgnored() {
        Booking b = at("c1", D, 1020, 1080, "CANCELLED");
        assertEquals(Kind.NONE, CheckInResolver.resolve("c1", true, Collections.singletonList(b), NOW).kind);
    }

    @Test
    public void rescanDuringCheckedInBookingIsAlready() {
        Booking first = at("c1", D, 1020, 1080, "CHECKED_IN");
        Booking next = at("c1", D, 1080, 1140, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Arrays.asList(next, first), D.atTime(17, 50));
        assertEquals(Kind.ALREADY, r.kind);
        assertSame(first, r.booking);
    }

    @Test
    public void nextBookingAfterFirstEnds() {
        Booking first = at("c1", D, 1020, 1080, "CHECKED_IN");
        Booking next = at("c1", D, 1080, 1140, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Arrays.asList(first, next), D.atTime(18, 0));
        assertEquals(Kind.SUCCESS, r.kind);
        assertSame(next, r.booking);
    }

    @Test
    public void midnightBookingCanCheckInLateEvening() {
        Booking midnight = at("c1", D.plusDays(1), 0, 60, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Collections.singletonList(midnight), D.atTime(23, 50));
        assertEquals(Kind.SUCCESS, r.kind);
        assertSame(midnight, r.booking);
    }

    @Test
    public void tomorrowsBookingAtThisCourtIsTooEarlyWithItsTime() {
        // Đến nhầm ngày: báo "chưa đến giờ" kèm ngày giờ mở check-in thay vì "không có lượt nào"
        Booking tomorrow = at("c1", D.plusDays(1), 600, 660, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Collections.singletonList(tomorrow), NOW);
        assertEquals(Kind.TOO_EARLY, r.kind);
        assertEquals(D.plusDays(1).atTime(9, 0), r.opensAt);
    }

    @Test
    public void wrongDayStillScansAndGivesTheRightDay() {
        Booking later = at("c1", D.plusDays(4), 1080, 1140, "BOOKED");
        Booking sooner = at("c1", D.plusDays(2), 480, 540, "BOOKED");
        Booking past = at("c1", D.minusDays(1), 1080, 1140, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Arrays.asList(later, past, sooner), NOW);
        assertEquals(Kind.TOO_EARLY, r.kind);
        assertSame(sooner, r.booking);
        assertEquals(D.plusDays(2).atTime(7, 0), r.opensAt);
    }

    @Test
    public void validBookingTodayBeatsAFutureOneAtTheSameCourt() {
        Booking now = at("c1", D, 1020, 1080, "BOOKED");
        Booking later = at("c1", D.plusDays(3), 1020, 1080, "BOOKED");
        Result r = CheckInResolver.resolve("c1", true, Arrays.asList(later, now), NOW);
        assertEquals(Kind.SUCCESS, r.kind);
        assertSame(now, r.booking);
    }

    @Test
    public void tonightsBookingBeatsTomorrowsMidnightBooking() {
        Booking tonight = at("c1", D, 1380, 1440, "BOOKED");          // 23:00–24:00
        Booking midnight = at("c1", D.plusDays(1), 0, 60, "BOOKED");  // 00:00–01:00 ngày mai
        Result r = CheckInResolver.resolve("c1", true, Arrays.asList(midnight, tonight), D.atTime(23, 50));
        assertEquals(Kind.SUCCESS, r.kind);
        assertSame(tonight, r.booking);
    }
}
