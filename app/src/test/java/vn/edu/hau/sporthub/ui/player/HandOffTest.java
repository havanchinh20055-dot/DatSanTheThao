package vn.edu.hau.sporthub.ui.player;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HandOffTest {
    @Test
    public void ownBookingIsRecognisedAfterReturningBooked() {
        HandOff h = new HandOff();
        h.remember(1080, 1140);
        h.returned(true);
        assertTrue(h.isMine(1080, 1140));
    }

    /** Quay lại từ màn xác nhận mà không đặt: người khác đặt mất khoảng đó thì phải báo. */
    @Test
    public void backingOutWithoutBookingForgetsTheRange() {
        HandOff h = new HandOff();
        h.remember(1080, 1140);
        h.returned(false);
        assertFalse(h.isMine(1080, 1140));
    }

    @Test
    public void otherRangeIsNotMine() {
        HandOff h = new HandOff();
        h.remember(1080, 1140);
        assertFalse(h.isMine(1080, 1170));
    }

    @Test
    public void clearForgetsTheRange() {
        HandOff h = new HandOff();
        h.remember(1080, 1140);
        h.clear();
        assertFalse(h.isMine(1080, 1140));
    }
}
