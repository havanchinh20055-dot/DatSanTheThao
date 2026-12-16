package vn.edu.hau.sporthub.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.Test;

import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.ui.owner.CourtForm;

public class SeedCourtsTest {
    @Test
    public void eightValidCourtsCoveringAllSports() {
        List<Court> all = SeedCourts.all("owner1");
        assertEquals(8, all.size());
        Set<Sport> sports = EnumSet.noneOf(Sport.class);
        for (Court c : all) {
            sports.add(c.sportEnum());
            assertEquals("owner1", c.ownerId);
            assertTrue(c.active);
            assertTrue(c.name, CourtForm.validate(c.name, c.sportEnum(), c.address, String.valueOf(c.pricePerHour),
                    c.openMinute, c.closeMinute, c.imageUrl).isEmpty());
        }
        assertEquals(EnumSet.allOf(Sport.class), sports);
    }

    @Test
    public void missingSkipsExistingNamesIgnoringCase() {
        List<Court> all = SeedCourts.all("o");
        String first = all.get(0).name;
        assertEquals(7, SeedCourts.missing(all, Collections.singleton(first.toUpperCase(Locale.ROOT))).size());
        List<String> names = new ArrayList<>();
        for (Court c : all) {
            names.add(c.name);
        }
        assertTrue(SeedCourts.missing(all, names).isEmpty());
    }
}
