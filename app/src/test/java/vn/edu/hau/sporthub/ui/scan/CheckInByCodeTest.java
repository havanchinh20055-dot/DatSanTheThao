package vn.edu.hau.sporthub.ui.scan;

import static org.junit.Assert.assertEquals;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import vn.edu.hau.sporthub.TestBookings;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.util.CheckInCode;

/** Check-in bằng mã nhập tay: tìm đúng lượt theo mã rồi xét trạng thái và giờ như khi quét QR. */
public class CheckInByCodeTest {
    private static CheckInResolver.Kind kind(Booking b) {
        return CheckInResolver.resolveByCode(CheckInCode.display(b.id), Collections.singletonList(b), NOW).kind;
    }

    @Test
    public void inWindowSucceeds() {
        assertEquals(CheckInResolver.Kind.SUCCESS, kind(TestBookings.booking(D, 1020, 1080, "BOOKED")));
        // Trong vòng 1 tiếng trước giờ chơi đã được check-in (17:10, lượt 18:00)
        assertEquals(CheckInResolver.Kind.SUCCESS, kind(TestBookings.booking(D, 1080, 1140, "BOOKED")));
    }

    @Test
    public void earlyLateCancelledAndAlready() {
        assertEquals(CheckInResolver.Kind.TOO_EARLY, kind(TestBookings.booking(D, 1200, 1260, "BOOKED")));
        assertEquals(CheckInResolver.Kind.TOO_EARLY, kind(TestBookings.booking(D.plusDays(5), 1020, 1080, "BOOKED")));
        assertEquals(CheckInResolver.Kind.ENDED, kind(TestBookings.booking(D, 900, 960, "BOOKED")));
        assertEquals(CheckInResolver.Kind.CANCELLED, kind(TestBookings.booking(D, 1020, 1080, "CANCELLED")));
        assertEquals(CheckInResolver.Kind.ALREADY, kind(TestBookings.booking(D, 1020, 1080, "CHECKED_IN")));
    }

    @Test
    public void tooEarlyCarriesOpeningTime() {
        Booking b = TestBookings.booking(D, 1200, 1260, "BOOKED");
        CheckInResolver.Result r = CheckInResolver.resolveByCode(CheckInCode.of(b.id),
                Collections.singletonList(b), NOW);
        assertEquals(D.atTime(19, 0), r.opensAt);
    }

    @Test
    public void codeOfSomeoneElsesBookingIsWrong() {
        Booking mine = TestBookings.booking(D, 1020, 1080, "BOOKED");
        Booking other = TestBookings.booking(D, 1200, 1260, "BOOKED");
        List<Booking> list = Collections.singletonList(mine);
        assertEquals(CheckInResolver.Kind.WRONG_CODE,
                CheckInResolver.resolveByCode(CheckInCode.of(other.id), list, NOW).kind);
        assertEquals(CheckInResolver.Kind.WRONG_CODE, CheckInResolver.resolveByCode("ZZZ-ZZZ", list, NOW).kind);
        assertEquals(CheckInResolver.Kind.WRONG_CODE, CheckInResolver.resolveByCode(null, list, NOW).kind);
    }

    @Test
    public void picksTheBookingTheCodeBelongsTo() {
        Booking a = TestBookings.booking(D, 900, 960, "BOOKED");
        Booking b = TestBookings.booking(D, 1020, 1080, "BOOKED");
        CheckInResolver.Result r = CheckInResolver.resolveByCode(CheckInCode.of(b.id), Arrays.asList(a, b), NOW);
        assertEquals(b, r.booking);
    }
}
