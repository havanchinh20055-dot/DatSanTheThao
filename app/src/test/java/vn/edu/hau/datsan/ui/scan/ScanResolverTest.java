package vn.edu.hau.datsan.ui.scan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.time.LocalDateTime;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.CheckInResult;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.util.QrPayload;

public class ScanResolverTest {
    private static Court court(long id, boolean open) {
        Court c = new Court();
        c.id = id;
        c.name = "Sân " + id;
        c.qrToken = "tok" + id;
        c.open = open;
        return c;
    }

    private static BookingDetails details(Court c) {
        Booking b = new Booking();
        b.id = 99;
        b.courtId = c.id;
        return new BookingDetails(b, c, null);
    }

    @Test
    public void garbageText_isInvalid_withoutLookingUpCourt() {
        ScanResolver.Outcome o = ScanResolver.resolve("https://example.com",
                p -> { fail("không được tra sân"); return null; },
                id -> { fail("không được check-in"); return null; });
        assertEquals(ScanResolver.Kind.INVALID, o.kind);
        assertNull(o.court);
        assertFalse(o.canBook());
    }

    @Test
    public void wellFormedButUnknownCourt_isInvalid_withoutCheckIn() {
        ScanResolver.Outcome o = ScanResolver.resolve(QrPayload.encode(7, "wrong"),
                p -> null,
                id -> { fail("không được check-in"); return null; });
        assertEquals(ScanResolver.Kind.INVALID, o.kind);
    }

    @Test
    public void checkInUsesTheCourtIdFromTheLookup() {
        Court c = court(5, true);
        long[] seen = {-1};
        ScanResolver.resolve(QrPayload.encode(5, "tok5"), p -> c, id -> {
            seen[0] = id;
            return new CheckInResult(CheckInResult.Outcome.NONE, null, null);
        });
        assertEquals(5, seen[0]);
    }

    @Test
    public void success_carriesCourtAndBooking() {
        Court c = court(5, true);
        BookingDetails d = details(c);
        ScanResolver.Outcome o = ScanResolver.resolve(QrPayload.encode(5, "tok5"), p -> c,
                id -> new CheckInResult(CheckInResult.Outcome.SUCCESS, d, null));
        assertEquals(ScanResolver.Kind.SUCCESS, o.kind);
        assertSame(c, o.court);
        assertSame(d, o.details);
        assertFalse(o.canBook());
    }

    @Test
    public void tooEarly_carriesOpeningTime() {
        Court c = court(5, true);
        LocalDateTime opens = LocalDateTime.of(2026, 12, 15, 16, 45);
        ScanResolver.Outcome o = ScanResolver.resolve(QrPayload.encode(5, "tok5"), p -> c,
                id -> new CheckInResult(CheckInResult.Outcome.TOO_EARLY, details(c), opens));
        assertEquals(ScanResolver.Kind.TOO_EARLY, o.kind);
        assertEquals(opens, o.opensAt);
    }

    @Test
    public void already_isNotBookable() {
        Court c = court(5, true);
        ScanResolver.Outcome o = ScanResolver.resolve(QrPayload.encode(5, "tok5"), p -> c,
                id -> new CheckInResult(CheckInResult.Outcome.ALREADY, details(c), null));
        assertEquals(ScanResolver.Kind.ALREADY, o.kind);
        assertFalse(o.canBook());
    }

    @Test
    public void none_atOpenCourt_offersBooking() {
        Court c = court(5, true);
        ScanResolver.Outcome o = ScanResolver.resolve(QrPayload.encode(5, "tok5"), p -> c,
                id -> new CheckInResult(CheckInResult.Outcome.NONE, null, null));
        assertEquals(ScanResolver.Kind.NONE, o.kind);
        assertSame(c, o.court);
        assertTrue(o.canBook());
    }

    @Test
    public void none_atClosedCourt_doesNotOfferBooking() {
        Court c = court(5, false);
        ScanResolver.Outcome o = ScanResolver.resolve(QrPayload.encode(5, "tok5"), p -> c,
                id -> new CheckInResult(CheckInResult.Outcome.NONE, null, null));
        assertEquals(ScanResolver.Kind.NONE, o.kind);
        assertFalse(o.canBook());
    }
}
