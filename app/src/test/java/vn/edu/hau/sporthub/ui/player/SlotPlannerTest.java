package vn.edu.hau.sporthub.ui.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

import vn.edu.hau.sporthub.ui.player.SlotPlanner.Pick;
import vn.edu.hau.sporthub.ui.player.SlotPlanner.State;

/** Sân 17:00–20:00 (1020–1200), lúc 17:10 ngày D. */
public class SlotPlannerTest {
    private final SlotPlanner p = new SlotPlanner();

    private static Set<Integer> set(Integer... minutes) {
        return new HashSet<>(Arrays.asList(minutes));
    }

    @Test
    public void startedSlotsArePastAndTakenSlotsAreTaken() {
        p.load(D, 1020, 1200, set(1110), NOW);
        assertEquals(Arrays.asList(1020, 1050, 1080, 1110, 1140, 1170), p.minutes());
        assertEquals(State.PAST, p.state(1020));
        assertEquals(State.FREE, p.state(1050));
        assertEquals(State.TAKEN, p.state(1110));
    }

    @Test
    public void onlyContiguousFreeSlotsCanBeSelected() {
        p.load(D, 1020, 1200, set(1110), NOW);
        assertEquals(Pick.SELECTED, p.toggle(1050));
        assertEquals(Pick.NOT_CONTIGUOUS, p.toggle(1140));
        assertEquals(Pick.UNAVAILABLE, p.toggle(1110));
        assertEquals(Pick.UNAVAILABLE, p.toggle(1020));
        assertFalse(p.canContinue());
        assertEquals(Pick.SELECTED, p.toggle(1080));
        assertTrue(p.canContinue());
        assertEquals(1050, p.start());
        assertEquals(1110, p.end());
        assertEquals(60, p.selectedMinutes());
        assertEquals(State.SELECTED, p.state(1080));
    }

    @Test
    public void tappingMiddleKeepsSlotsBeforeIt() {
        p.load(D.plusDays(1), 1020, 1200, set(), NOW);
        p.toggle(1020);
        p.toggle(1050);
        p.toggle(1080);
        assertEquals(Pick.DESELECTED, p.toggle(1050));
        assertEquals(1020, p.start());
        assertEquals(1050, p.end());
    }

    @Test
    public void reloadDropsSelectionWhenASelectedSlotIsTaken() {
        p.load(D, 1020, 1200, set(), NOW);
        p.toggle(1050);
        p.toggle(1080);
        assertEquals(SlotPlanner.Drop.TAKEN, p.load(D, 1020, 1200, set(1080), NOW));
        assertEquals(-1, p.start());
        assertEquals(-1, p.end());
        assertEquals(State.TAKEN, p.state(1080));
    }

    @Test
    public void reloadKeepsSelectionWhenOtherSlotsChange() {
        p.load(D, 1020, 1200, set(), NOW);
        p.toggle(1050);
        p.toggle(1080);
        assertEquals(SlotPlanner.Drop.NONE, p.load(D, 1020, 1200, set(1170), NOW));
        assertEquals(1050, p.start());
    }

    @Test
    public void reloadDropsSelectionOutsideNewHours() {
        p.load(D.plusDays(1), 1020, 1200, set(), NOW);
        p.toggle(1140);
        p.toggle(1170);
        assertEquals(SlotPlanner.Drop.UNAVAILABLE, p.load(D.plusDays(1), 1020, 1140, set(), NOW));
        assertEquals(-1, p.start());
    }

    /** Ô đang chọn vừa tới giờ bắt đầu: bỏ chọn nhưng không phải "người khác vừa đặt". */
    @Test
    public void reloadReportsUnavailableWhenASelectedSlotStarts() {
        p.load(D, 1020, 1200, set(), NOW);
        p.toggle(1050);
        p.toggle(1080);
        assertEquals(SlotPlanner.Drop.UNAVAILABLE, p.load(D, 1020, 1200, set(), NOW.plusMinutes(21)));
        assertEquals(-1, p.start());
    }

    @Test
    public void changingDateClearsSelectionSilently() {
        p.load(D, 1020, 1200, set(), NOW);
        p.toggle(1050);
        assertEquals(SlotPlanner.Drop.NONE, p.load(D.plusDays(1), 1020, 1200, set(), NOW));
        assertEquals(-1, p.start());
    }

    @Test
    public void lastSlotEndsAtMidnight() {
        p.load(D.plusDays(1), 1320, 1440, set(), NOW);
        p.toggle(1380);
        p.toggle(1410);
        assertEquals(1440, p.end());
    }
}
