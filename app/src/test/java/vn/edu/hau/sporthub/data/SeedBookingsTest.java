package vn.edu.hau.sporthub.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static vn.edu.hau.sporthub.TestBookings.D;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import vn.edu.hau.sporthub.data.SeedBookings.Item;
import vn.edu.hau.sporthub.data.SeedBookings.Outcome;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.util.TimeUtils;

public class SeedBookingsTest {
    private List<Court> courts;

    @Before
    public void setUp() {
        courts = SeedCourts.all("o");
        for (int i = 0; i < courts.size(); i++) {
            courts.get(i).id = "c" + i;
        }
    }

    @Test
    public void planCoversThirteenPastDaysInsideOpeningHours() {
        List<Item> plan = SeedBookings.plan(courts, D);
        assertEquals(26, plan.size());
        for (Item it : plan) {
            assertTrue(it.date.isBefore(D));
            assertFalse(it.date.isBefore(D.minusDays(13)));
            assertTrue(it.start >= it.court.openMinute);
            assertTrue(it.end <= it.court.closeMinute);
            assertTrue(it.end - it.start >= 60);
            assertEquals(0, it.start % 30);
            assertEquals(0, it.end % 30);
        }
    }

    @Test
    public void planHasNoOverlapOnSameCourtAndDay() {
        List<Item> plan = SeedBookings.plan(courts, D);
        for (int i = 0; i < plan.size(); i++) {
            for (int j = i + 1; j < plan.size(); j++) {
                Item a = plan.get(i);
                Item b = plan.get(j);
                if (a.court.id.equals(b.court.id) && a.date.equals(b.date)) {
                    assertFalse(TimeUtils.isOverlap(a.start, a.end, b.start, b.end));
                }
            }
        }
    }

    @Test
    public void outcomesMostlyCheckedIn() {
        Map<Outcome, Integer> n = new EnumMap<>(Outcome.class);
        for (Outcome o : Outcome.values()) {
            n.put(o, 0);
        }
        for (Item it : SeedBookings.plan(courts, D)) {
            n.put(it.outcome, n.get(it.outcome) + 1);
        }
        assertTrue(n.get(Outcome.CHECKED_IN) > n.get(Outcome.NO_SHOW));
        assertTrue(n.get(Outcome.NO_SHOW) >= 1);
        assertTrue(n.get(Outcome.CANCELLED) >= 1);
    }

    @Test
    public void bookingIdIsStableAndEmptyCourtsGiveNothing() {
        Item it = SeedBookings.plan(courts, D).get(0);
        assertEquals(SeedBookings.bookingId("u1", it), SeedBookings.bookingId("u1", SeedBookings.plan(courts, D).get(0)));
        assertTrue(SeedBookings.bookingId("u1", it).startsWith("seed_u1_"));
        assertTrue(SeedBookings.plan(Collections.emptyList(), D).isEmpty());
    }
}
