package vn.edu.hau.sporthub.ui.owner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;

import org.junit.Test;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.ui.owner.CourtForm.Field;

public class CourtFormTest {
    @Test
    public void valid_hasNoErrors() {
        assertTrue(CourtForm.validate("Sân A", Sport.TENNIS, "1 Láng", "250.000", 360, 1320, "").isEmpty());
    }

    @Test
    public void parsePriceAcceptsGroupedInput() {
        assertEquals(Long.valueOf(250_000), CourtForm.parsePrice("250 000đ"));
        assertEquals(Long.valueOf(1_500_000), CourtForm.parsePrice("1.500.000"));
        assertNull(CourtForm.parsePrice("abc"));
        assertNull(CourtForm.parsePrice(""));
    }

    @Test
    public void allWrong_reportedInFieldOrder() {
        Map<Field, Integer> e = CourtForm.validate(" ", null, "", "0", 600, 630, "ftp://x");
        assertEquals(Arrays.asList(Field.NAME, Field.SPORT, Field.ADDRESS, Field.PRICE, Field.HOURS, Field.IMAGE_URL),
                new ArrayList<>(e.keySet()));
        assertEquals(Integer.valueOf(R.string.err_hours_invalid), e.get(Field.HOURS));
    }

    @Test
    public void hoursMustBeWholeHoursInsideSixToTwentyTwo() {
        assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 1320, 360, "").containsKey(Field.HOURS));
        assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 390, 1320, "").containsKey(Field.HOURS));
        assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 300, 1320, "").containsKey(Field.HOURS));
        assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 360, 1380, "").containsKey(Field.HOURS));
        assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 0, 1440, "").containsKey(Field.HOURS));
        assertFalse(CourtForm.validate("A", Sport.TENNIS, "x", "1", 360, 1320, "").containsKey(Field.HOURS));
        assertFalse(CourtForm.validate("A", Sport.TENNIS, "x", "1", 480, 1020, "").containsKey(Field.HOURS));
        assertFalse(CourtForm.validate("A", Sport.TENNIS, "x", "1", 1260, 1320, "").containsKey(Field.HOURS));
    }

    @Test
    public void priceAboveLimitRejected() {
        assertEquals(Integer.valueOf(R.string.err_price_invalid),
                CourtForm.validate("A", Sport.TENNIS, "x", "10.000.001", 360, 1320, "").get(Field.PRICE));
    }

    private static String repeat(String s, int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) {
            b.append(s);
        }
        return b.toString();
    }

    @Test
    public void addressAndUrlLengthLimited() {
        assertEquals(Integer.valueOf(R.string.err_address_too_long),
                CourtForm.validate("A", Sport.TENNIS, repeat("x", 201), "1", 360, 1320, "").get(Field.ADDRESS));
        assertFalse(CourtForm.validate("A", Sport.TENNIS, repeat("x", 200), "1", 360, 1320, "").containsKey(Field.ADDRESS));
        assertTrue(CourtForm.validate("A", Sport.TENNIS, "x", "1", 360, 1320, "https://" + repeat("a", 1000))
                .containsKey(Field.IMAGE_URL));
    }
}
