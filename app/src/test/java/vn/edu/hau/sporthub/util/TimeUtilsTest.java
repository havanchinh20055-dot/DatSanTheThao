package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TimeUtilsTest {
    @Test
    public void formatsMinuteOfDay() {
        assertEquals("06:00", TimeUtils.formatMinute(360));
        assertEquals("22:30", TimeUtils.formatMinute(1350));
        assertEquals("00:00", TimeUtils.formatMinute(0));
    }

    @Test
    public void roundsToNearestHalfHourWithinDay() {
        assertEquals(360, TimeUtils.roundToHalfHour(374));   // 06:14 → 06:00
        assertEquals(390, TimeUtils.roundToHalfHour(375));   // 06:15 → 06:30
        assertEquals(1440, TimeUtils.roundToHalfHour(1430)); // 23:50 → 24:00
        assertEquals(0, TimeUtils.roundToHalfHour(0));
    }

    @Test
    public void overlapIsHalfOpen() {
        assertTrue(TimeUtils.isOverlap(600, 660, 630, 720));
        assertFalse(TimeUtils.isOverlap(600, 660, 660, 720)); // chạm mép không tính là trùng
        assertTrue(TimeUtils.isOverlap(600, 720, 630, 660));
        assertFalse(TimeUtils.isOverlap(660, 720, 600, 660));
    }
}
