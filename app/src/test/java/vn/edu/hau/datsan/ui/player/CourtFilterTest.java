package vn.edu.hau.datsan.ui.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.model.Sport;

public class CourtFilterTest {

    private static Court court(long id, String name, Sport sport, String address, String district,
                               int price, double rating) {
        Court c = new Court();
        c.id = id;
        c.name = name;
        c.sport = sport;
        c.address = address;
        c.district = district;
        c.priceNormal = price;
        c.pricePeak = price + 100_000;
        c.rating = rating;
        return c;
    }

    private final Court hoangMai = court(1, "Sân bóng Hoàng Mai · Sân 1", Sport.FOOTBALL,
            "12 Tam Trinh", "Hoàng Mai", 250_000, 4.8);
    private final Court thangLong = court(2, "Cầu lông Thăng Long · Sân 3", Sport.BADMINTON,
            "45 Nguyễn Trãi", "Thanh Xuân", 90_000, 4.6);
    private final Court tamTrinhBad = court(3, "Cầu lông Đông Đô", Sport.BADMINTON,
            "88 Lĩnh Nam", "Hoàng Mai", 110_000, 4.9);
    private final Court myDinh = court(4, "Tennis Mỹ Đình · Sân 1", Sport.TENNIS,
            "1 Lê Đức Thọ", "Nam Từ Liêm", 400_000, 4.7);

    private final List<Court> all = Arrays.asList(hoangMai, thangLong, tamTrinhBad, myDinh);

    private static Map<Long, Integer> free(long... idAndCount) {
        Map<Long, Integer> m = new HashMap<>();
        for (int i = 0; i < idAndCount.length; i += 2) m.put(idAndCount[i], (int) idAndCount[i + 1]);
        return m;
    }

    private static List<Long> ids(List<Court> courts) {
        List<Long> out = new ArrayList<>();
        for (Court c : courts) out.add(c.id);
        return out;
    }

    @Test
    public void emptyFilterKeepsAllInOriginalOrder() {
        assertEquals(Arrays.asList(1L, 2L, 3L, 4L), ids(new CourtFilter().apply(all, free())));
    }

    @Test
    public void queryWithoutDiacriticsMatchesDistrict() {
        CourtFilter f = new CourtFilter();
        f.query = "hoang mai";
        assertEquals(Arrays.asList(1L, 3L), ids(f.apply(all, free())));
    }

    @Test
    public void queryMatchesNameAndAddressIgnoringCaseAndSpaces() {
        CourtFilter f = new CourtFilter();
        f.query = "  THĂNG   long ";
        assertEquals(Arrays.asList(2L), ids(f.apply(all, free())));
        f.query = "le duc tho";
        assertEquals(Arrays.asList(4L), ids(f.apply(all, free())));
    }

    @Test
    public void sportFilterKeepsOnlyThatSport() {
        CourtFilter f = new CourtFilter();
        f.sport = Sport.BADMINTON;
        assertEquals(Arrays.asList(2L, 3L), ids(f.apply(all, free())));
    }

    @Test
    public void queryAndSportCombine() {
        CourtFilter f = new CourtFilter();
        f.query = "hoang mai";
        f.sport = Sport.BADMINTON;
        assertEquals(Arrays.asList(3L), ids(f.apply(all, free())));
    }

    @Test
    public void priceRangeIsInclusiveOnNormalPrice() {
        CourtFilter f = new CourtFilter();
        f.minPrice = 90_000;
        f.maxPrice = 250_000;
        assertEquals(Arrays.asList(1L, 2L, 3L), ids(f.apply(all, free())));
    }

    @Test
    public void freeTodayOnlyDropsFullAndUnknownCourts() {
        CourtFilter f = new CourtFilter();
        f.freeTodayOnly = true;
        assertEquals(Arrays.asList(1L, 4L), ids(f.apply(all, free(1, 5, 2, 0, 4, 1))));
    }

    @Test
    public void sortByPriceAscending() {
        CourtFilter f = new CourtFilter();
        f.sort = CourtFilter.Sort.PRICE_ASC;
        assertEquals(Arrays.asList(2L, 3L, 1L, 4L), ids(f.apply(all, free())));
    }

    @Test
    public void sortByPriceDescending() {
        CourtFilter f = new CourtFilter();
        f.sort = CourtFilter.Sort.PRICE_DESC;
        assertEquals(Arrays.asList(4L, 1L, 3L, 2L), ids(f.apply(all, free())));
    }

    @Test
    public void sortByRatingHighestFirst() {
        CourtFilter f = new CourtFilter();
        f.sort = CourtFilter.Sort.RATING;
        assertEquals(Arrays.asList(3L, 1L, 4L, 2L), ids(f.apply(all, free())));
    }

    @Test
    public void applyDoesNotModifyInput() {
        List<Court> input = new ArrayList<>(all);
        CourtFilter f = new CourtFilter();
        f.sort = CourtFilter.Sort.PRICE_DESC;
        f.apply(input, free());
        assertEquals(Arrays.asList(1L, 2L, 3L, 4L), ids(input));
    }

    @Test
    public void sheetFiltersCountIgnoresQueryAndSport() {
        CourtFilter f = new CourtFilter();
        f.query = "abc";
        f.sport = Sport.TENNIS;
        assertEquals(0, f.sheetFilterCount());
        assertFalse(f.hasSheetFilters());
        f.minPrice = 100_000;
        f.freeTodayOnly = true;
        f.sort = CourtFilter.Sort.RATING;
        assertEquals(3, f.sheetFilterCount());
        assertTrue(f.hasSheetFilters());
    }

    @Test
    public void clearSheetFiltersKeepsQueryAndSport() {
        CourtFilter f = new CourtFilter();
        f.query = "abc";
        f.sport = Sport.TENNIS;
        f.maxPrice = 200_000;
        f.sort = CourtFilter.Sort.PRICE_ASC;
        f.clearSheetFilters();
        assertEquals("abc", f.query);
        assertEquals(Sport.TENNIS, f.sport);
        assertFalse(f.hasSheetFilters());
    }
}
