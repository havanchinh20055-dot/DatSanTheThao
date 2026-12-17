package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ChartScaleTest {
    @Test
    public void niceMaxRoundsUpToFriendlyStep() {
        assertEquals(1, ChartScale.niceMax(0));
        assertEquals(1, ChartScale.niceMax(1));
        assertEquals(1200, ChartScale.niceMax(1100));
        assertEquals(3000000, ChartScale.niceMax(2600000));
        assertEquals(10000, ChartScale.niceMax(9100));
    }

    @Test
    public void highlightIsFirstLargestOrMinusOne() {
        assertEquals(1, ChartScale.highlight(new long[]{0, 5, 5, 2}));
        assertEquals(-1, ChartScale.highlight(new long[]{0, 0}));
    }
}
