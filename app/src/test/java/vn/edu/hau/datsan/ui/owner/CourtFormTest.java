package vn.edu.hau.datsan.ui.owner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Map;

import vn.edu.hau.datsan.data.model.Sport;

public class CourtFormTest {
    private static Map<CourtForm.Field, CourtForm.Error> check(String name, Sport sport, String type,
                                                               String address, String district,
                                                               String normal, String peak) {
        return CourtForm.validate(name, sport, type, address, district, normal, peak);
    }

    private static Map<CourtForm.Field, CourtForm.Error> valid() {
        return check("Sân 1", Sport.FOOTBALL, "Sân 5 người", "12 Tam Trinh", "Hoàng Mai", "250.000", "350.000");
    }

    @Test
    public void completeForm_hasNoErrors() {
        assertTrue(valid().isEmpty());
    }

    @Test
    public void blankFields_areRequired_inFormOrder() {
        Map<CourtForm.Field, CourtForm.Error> e = check("  ", null, "", " ", "", "", "");
        assertEquals(new ArrayList<>(java.util.Arrays.asList(
                CourtForm.Field.NAME, CourtForm.Field.SPORT, CourtForm.Field.TYPE, CourtForm.Field.ADDRESS,
                CourtForm.Field.DISTRICT, CourtForm.Field.PRICE_NORMAL, CourtForm.Field.PRICE_PEAK)),
                new ArrayList<>(e.keySet()));
        for (CourtForm.Error err : e.values()) assertEquals(CourtForm.Error.REQUIRED, err);
    }

    @Test
    public void peakBelowNormal_isRejectedOnPeakField() {
        Map<CourtForm.Field, CourtForm.Error> e =
                check("Sân 1", Sport.FOOTBALL, "Sân 5 người", "12 Tam Trinh", "Hoàng Mai", "300.000", "250.000");
        assertEquals(1, e.size());
        assertEquals(CourtForm.Error.PEAK_BELOW_NORMAL, e.get(CourtForm.Field.PRICE_PEAK));
    }

    @Test
    public void peakEqualToNormal_isAllowed() {
        assertTrue(check("Sân 1", Sport.TENNIS, "Sân cứng", "1 Lê Đức Thọ", "Nam Từ Liêm", "200000", "200000")
                .isEmpty());
    }

    @Test
    public void zeroOrGarbagePrice_isInvalid() {
        Map<CourtForm.Field, CourtForm.Error> e =
                check("Sân 1", Sport.FOOTBALL, "Sân 5 người", "12 Tam Trinh", "Hoàng Mai", "0", "abc");
        assertEquals(CourtForm.Error.INVALID_PRICE, e.get(CourtForm.Field.PRICE_NORMAL));
        assertEquals(CourtForm.Error.INVALID_PRICE, e.get(CourtForm.Field.PRICE_PEAK));
    }

    @Test
    public void priceAboveCap_isTooHigh() {
        Map<CourtForm.Field, CourtForm.Error> e =
                check("Sân 1", Sport.FOOTBALL, "Sân 5 người", "12 Tam Trinh", "Hoàng Mai", "250.000", "20.000.000");
        assertEquals(CourtForm.Error.TOO_HIGH, e.get(CourtForm.Field.PRICE_PEAK));
    }

    @Test
    public void peakNotComparedWhenNormalIsInvalid() {
        Map<CourtForm.Field, CourtForm.Error> e =
                check("Sân 1", Sport.FOOTBALL, "Sân 5 người", "12 Tam Trinh", "Hoàng Mai", "", "100.000");
        assertEquals(CourtForm.Error.REQUIRED, e.get(CourtForm.Field.PRICE_NORMAL));
        assertNull(e.get(CourtForm.Field.PRICE_PEAK));
    }

    @Test
    public void tooLongName_isRejected() {
        String longName = new String(new char[CourtForm.NAME_MAX + 1]).replace('\0', 'a');
        Map<CourtForm.Field, CourtForm.Error> e =
                check(longName, Sport.FOOTBALL, "Sân 5 người", "12 Tam Trinh", "Hoàng Mai", "250000", "350000");
        assertEquals(CourtForm.Error.TOO_LONG, e.get(CourtForm.Field.NAME));
    }

    @Test
    public void parsePrice_acceptsGroupedDigitsAndCurrency() {
        assertEquals(Integer.valueOf(250000), CourtForm.parsePrice("250.000"));
        assertEquals(Integer.valueOf(250000), CourtForm.parsePrice(" 250 000đ "));
        assertEquals(Integer.valueOf(1500000), CourtForm.parsePrice("1,500,000"));
        assertNull(CourtForm.parsePrice(""));
        assertNull(CourtForm.parsePrice("12a"));
        assertNull(CourtForm.parsePrice("99999999999"));
    }

    @Test
    public void groupDigits_insertsDotsEveryThreeDigits() {
        assertEquals("", CourtForm.groupDigits(""));
        assertEquals("900", CourtForm.groupDigits("900"));
        assertEquals("250.000", CourtForm.groupDigits("250000"));
        assertEquals("1.500.000", CourtForm.groupDigits("1.500000"));
        assertEquals("12", CourtForm.groupDigits("012"));
    }
}
