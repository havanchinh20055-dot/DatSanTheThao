package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimeUtilsTest {
    @Test
    public void formatsMinuteOfDay() {
        assertEquals("06:00", TimeUtils.formatMinute(360));
        assertEquals("22:30", TimeUtils.formatMinute(1350));
        assertEquals("00:00", TimeUtils.formatMinute(0));
    }
}
