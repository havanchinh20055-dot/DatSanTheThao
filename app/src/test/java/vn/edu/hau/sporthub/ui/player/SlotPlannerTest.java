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

/** Sân 17:00–21:00 (1020–1260), mỗi khung 1 giờ, lúc 17:10 ngày D. */
public class SlotPlannerTest {
    private final SlotPlanner p = new SlotPlanner();

    private static Set<Integer> set(Integer... minutes) {
        return new HashSet<>(Arrays.asList(minutes));
    }

    @Test
    public void startedSlotsArePastAndTakenSlotsAreTaken() {
        p.load(D, 1020, 1260, set(1140), NOW);
        assertEquals(Arrays.asList(1020, 1080, 1140, 1200), p.minutes());
        assertEquals(State.PAST, p.state(1020));
        assertEquals(State.FREE, p.state(1080));
        assertEquals(State.TAKEN, p.state(1140));
    }

    @Test
    public void legacyHalfHourCourtShowsOnlyWholeHourFrames() {
        p.load(D.plusDays(1), 330, 1290, set(), NOW); // 05:30 – 21:30
        assertEquals(Integer.valueOf(360), p.minutes().get(0));
        assertEquals(Integer.valueOf(1200), p.minutes().get(p.minutes().size() - 1));
    }

    @Test
    public void oneFrameIsEnoughAndOnlyContiguousFramesCanBeAdded() {
        p.load(D, 1020, 1260, set(1140), NOW);
        assertFalse(p.canContinue());
        assertEquals(Pick.SELECTED, p.toggle(1080));
        assertTrue(p.canContinue());
        assertEquals(Pick.NOT_CONTIGUOUS, p.toggle(1200));
        assertEquals(Pick.UNAVAILABLE, p.toggle(1140));
        assertEquals(Pick.UNAVAILABLE, p.toggle(1020));
        assertEquals(1080, p.start());
        assertEquals(1140, p.end());
        assertEquals(60, p.selectedMinutes());
        assertEquals(State.SELECTED, p.state(1080));
    }

    @Test
    public void contiguousFramesAddUp() {
        p.load(D.plusDays(1), 1020, 1260, set(), NOW);
        assertEquals(Pick.SELECTED, p.toggle(1080));
        assertEquals(Pick.SELECTED, p.toggle(1140));
        assertEquals(1080, p.start());
        assertEquals(1200, p.end());
        assertEquals(120, p.selectedMinutes());
    }

    @Test
    public void tappingMiddleKeepsSlotsBeforeIt() {
        p.load(D.plusDays(1), 1020, 1260, set(), NOW);
        p.toggle(1020);
        p.toggle(1080);
        p.toggle(1140);
        assertEquals(Pick.DESELECTED, p.toggle(1080));
        assertEquals(1020, p.start());
        assertEquals(1080, p.end());
    }

    @Test
    public void reloadDropsSelectionWhenASelectedSlotIsTaken() {
        p.load(D, 1020, 1260, set(), NOW);
        p.toggle(1080);
        p.toggle(1140);
        assertEquals(SlotPlanner.Drop.TAKEN, p.load(D, 1020, 1260, set(1140), NOW));
        assertEquals(-1, p.start());
        assertEquals(-1, p.end());
        assertEquals(State.TAKEN, p.state(1140));
    }

    @Test
    public void reloadKeepsSelectionWhenOtherSlotsChange() {
        p.load(D, 1020, 1260, set(), NOW);
        p.toggle(1080);
        p.toggle(1140);
        assertEquals(SlotPlanner.Drop.NONE, p.load(D, 1020, 1260, set(1200), NOW));
        assertEquals(1080, p.start());
    }

    @Test
    public void reloadDropsSelectionOutsideNewHours() {
        p.load(D.plusDays(1), 1020, 1260, set(), NOW);
        p.toggle(1140);
        p.toggle(1200);
        assertEquals(SlotPlanner.Drop.UNAVAILABLE, p.load(D.plusDays(1), 1020, 1200, set(), NOW));
        assertEquals(-1, p.start());
    }

    /** Khung đang chọn vừa tới giờ bắt đầu: bỏ chọn nhưng không phải "người khác vừa đặt". */
    @Test
    public void reloadReportsUnavailableWhenASelectedSlotStarts() {
        p.load(D, 1020, 1260, set(), NOW);
        p.toggle(1080);
        assertEquals(SlotPlanner.Drop.UNAVAILABLE, p.load(D, 1020, 1260, set(), NOW.plusMinutes(50)));
        assertEquals(-1, p.start());
    }

    @Test
    public void changingDateClearsSelectionSilently() {
        p.load(D, 1020, 1260, set(), NOW);
        p.toggle(1080);
        assertEquals(SlotPlanner.Drop.NONE, p.load(D.plusDays(1), 1020, 1260, set(), NOW));
        assertEquals(-1, p.start());
    }

    @Test
    public void lastFrameEndsAtClosing() {
        p.load(D.plusDays(1), 1260, 1320, set(), NOW); // 21:00 – 22:00
        p.toggle(1260);
        assertEquals(1320, p.end());
    }
}
