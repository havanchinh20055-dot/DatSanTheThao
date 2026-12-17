package vn.edu.hau.sporthub.ui.player;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import vn.edu.hau.sporthub.R;

public class BookingConfirmViewModelTest {
    @Test
    public void slotGoneErrorsSendPlayerBackToTheGrid() {
        assertTrue(BookingConfirmViewModel.isBlocking(R.string.err_slot_taken));
        assertTrue(BookingConfirmViewModel.isBlocking(R.string.err_court_unavailable));
        assertTrue(BookingConfirmViewModel.isBlocking(R.string.err_slot_past));
    }

    @Test
    public void networkErrorsCanBeRetriedHere() {
        assertFalse(BookingConfirmViewModel.isBlocking(R.string.err_no_network));
        assertFalse(BookingConfirmViewModel.isBlocking(R.string.err_generic));
    }
}
