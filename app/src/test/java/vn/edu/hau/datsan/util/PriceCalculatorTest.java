package vn.edu.hau.datsan.util;

import static org.junit.Assert.*;

import org.junit.Test;

public class PriceCalculatorTest {

    @Test
    public void peakHoursAreFrom17To21Start() {
        assertFalse(PriceCalculator.isPeakHour(16));
        assertTrue(PriceCalculator.isPeakHour(17));
        assertTrue(PriceCalculator.isPeakHour(21));
        assertFalse(PriceCalculator.isPeakHour(22));
    }

    @Test
    public void priceForHourPicksPeakOrNormal() {
        assertEquals(250000, PriceCalculator.priceForHour(16, 250000, 350000));
        assertEquals(350000, PriceCalculator.priceForHour(17, 250000, 350000));
    }

    @Test
    public void totalPriceSumsEachHour() {
        assertEquals(250000 + 350000 + 350000, PriceCalculator.totalPrice(16, 19, 250000, 350000));
        assertEquals(300000, PriceCalculator.totalPrice(22, 23, 300000, 400000));
    }
}
