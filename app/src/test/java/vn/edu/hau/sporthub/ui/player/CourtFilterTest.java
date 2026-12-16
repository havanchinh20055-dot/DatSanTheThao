package vn.edu.hau.sporthub.ui.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;

public class CourtFilterTest {
    private final List<Court> courts = Arrays.asList(
            court("Sân Cầu Lông Đức Giang", Sport.BADMINTON),
            court("Bóng đá Mỹ Đình", Sport.FOOTBALL),
            court("Cầu lông Thanh Xuân", Sport.BADMINTON));

    private static Court court(String name, Sport sport) {
        Court c = new Court();
        c.name = name;
        c.sport = sport.key();
        return c;
    }

    private static List<String> names(String... n) {
        return Arrays.asList(n);
    }

    private static List<String> names(List<Court> list) {
        List<String> out = new ArrayList<>();
        for (Court c : list) {
            out.add(c.name);
        }
        return out;
    }

    @Test
    public void searchIgnoresAccentsCaseAndSpaces() {
        assertEquals(names("Cầu lông Thanh Xuân", "Sân Cầu Lông Đức Giang"),
                names(CourtFilter.apply(courts, "  CAU long ", null)));
    }

    @Test
    public void sportChipCombinesWithSearch() {
        assertEquals(names("Bóng đá Mỹ Đình"), names(CourtFilter.apply(courts, "", Sport.FOOTBALL)));
        assertTrue(CourtFilter.apply(courts, "my dinh", Sport.BADMINTON).isEmpty());
    }

    @Test
    public void emptyQueryAllSportsReturnsAllSortedByName() {
        assertEquals(3, CourtFilter.apply(courts, "", null).size());
        assertEquals("Bóng đá Mỹ Đình", CourtFilter.apply(courts, null, null).get(0).name);
    }
}
