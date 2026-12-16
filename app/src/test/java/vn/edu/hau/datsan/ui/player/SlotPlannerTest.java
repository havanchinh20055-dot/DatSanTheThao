package vn.edu.hau.datsan.ui.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingStatus;

public class SlotPlannerTest {
    private static final long ME = 7;
    private static final long OTHER = 9;
    private static final LocalDate DAY = LocalDate.of(2026, 12, 18);
    private static final LocalDateTime MORNING_BEFORE = DAY.atTime(5, 30);

    private SlotPlanner p;

    private static Booking booking(long user, int start, int end) {
        Booking b = new Booking();
        b.userId = user;
        b.date = DAY;
        b.startHour = start;
        b.endHour = end;
        b.status = BookingStatus.BOOKED;
        return b;
    }

    @Before
    public void setUp() {
        p = new SlotPlanner(ME);
        p.load(DAY, Arrays.asList(booking(OTHER, 8, 10), booking(ME, 19, 20)), MORNING_BEFORE);
    }

    @Test
    public void hoursRunFrom6To22() {
        List<Integer> h = SlotPlanner.hours();
        assertEquals(17, h.size());
        assertEquals(Integer.valueOf(6), h.get(0));
        assertEquals(Integer.valueOf(22), h.get(16));
    }

    @Test
    public void statesReflectBookingsOwnerAndFreeSlots() {
        assertEquals(SlotPlanner.State.FREE, p.state(6));
        assertEquals(SlotPlanner.State.TAKEN, p.state(8));
        assertEquals(SlotPlanner.State.TAKEN, p.state(9));
        assertEquals(SlotPlanner.State.FREE, p.state(10));
        assertEquals(SlotPlanner.State.MINE, p.state(19));
    }

    @Test
    public void slotIsPastFromItsStartMinute() {
        p.load(DAY, Collections.emptyList(), DAY.atTime(14, 0));
        assertEquals(SlotPlanner.State.PAST, p.state(13));
        assertEquals(SlotPlanner.State.PAST, p.state(14));
        assertEquals(SlotPlanner.State.FREE, p.state(15));
    }

    @Test
    public void pickingAdjacentSlotsGrowsSelection() {
        assertEquals(SlotPlanner.Pick.SELECTED, p.toggle(17));
        assertEquals(SlotPlanner.Pick.SELECTED, p.toggle(18));
        assertEquals(SlotPlanner.Pick.SELECTED, p.toggle(16));
        assertEquals(Arrays.asList(16, 17, 18), p.selection());
        assertEquals(16, p.startHour());
        assertEquals(19, p.endHour());
        assertEquals(SlotPlanner.State.SELECTED, p.state(17));
    }

    @Test
    public void pickingNonAdjacentSlotIsRefused() {
        p.toggle(11);
        assertEquals(SlotPlanner.Pick.NOT_CONTIGUOUS, p.toggle(13));
        assertEquals(Arrays.asList(11), p.selection());
    }

    @Test
    public void takenMineAndPastSlotsCannotBePicked() {
        assertEquals(SlotPlanner.Pick.UNAVAILABLE, p.toggle(8));
        assertEquals(SlotPlanner.Pick.UNAVAILABLE, p.toggle(19));
        p.load(DAY, Collections.emptyList(), DAY.atTime(12, 10));
        assertEquals(SlotPlanner.Pick.UNAVAILABLE, p.toggle(12));
        assertTrue(p.selection().isEmpty());
    }

    @Test
    public void tappingSelectedEndRemovesOnlyIt() {
        p.toggle(14);
        p.toggle(15);
        p.toggle(16);
        assertEquals(SlotPlanner.Pick.DESELECTED, p.toggle(16));
        assertEquals(Arrays.asList(14, 15), p.selection());
        assertEquals(SlotPlanner.Pick.DESELECTED, p.toggle(14));
        assertEquals(Arrays.asList(15), p.selection());
    }

    @Test
    public void tappingSelectedMiddleKeepsSlotsBeforeIt() {
        p.toggle(14);
        p.toggle(15);
        p.toggle(16);
        p.toggle(17);
        assertEquals(SlotPlanner.Pick.DESELECTED, p.toggle(16));
        assertEquals(Arrays.asList(14, 15), p.selection());
    }

    @Test
    public void emptySelectionHasNoRange() {
        assertEquals(-1, p.startHour());
        assertEquals(-1, p.endHour());
    }

    @Test
    public void loadingAnotherDateClearsSelection() {
        p.toggle(14);
        assertFalse(p.load(DAY.plusDays(1), Collections.emptyList(), MORNING_BEFORE));
        assertTrue(p.selection().isEmpty());
    }

    @Test
    public void reloadSameDateKeepsSelectionWhenStillFree() {
        p.toggle(14);
        p.toggle(15);
        assertFalse(p.load(DAY, new ArrayList<>(), DAY.atTime(9, 0)));
        assertEquals(Arrays.asList(14, 15), p.selection());
    }

    @Test
    public void reloadDropsSelectionWhenASlotWasTakenOrPassed() {
        p.toggle(14);
        p.toggle(15);
        assertTrue(p.load(DAY, Arrays.asList(booking(OTHER, 15, 16)), MORNING_BEFORE));
        assertTrue(p.selection().isEmpty());

        p.toggle(14);
        assertTrue(p.load(DAY, new ArrayList<>(), DAY.atTime(14, 0)));
        assertTrue(p.selection().isEmpty());
    }

    @Test
    public void cancelledBookingsDoNotBlockSlots() {
        Booking b = booking(OTHER, 11, 12);
        b.status = BookingStatus.CANCELLED;
        p.load(DAY, Collections.singletonList(b), MORNING_BEFORE);
        assertEquals(SlotPlanner.State.FREE, p.state(11));
    }
}
