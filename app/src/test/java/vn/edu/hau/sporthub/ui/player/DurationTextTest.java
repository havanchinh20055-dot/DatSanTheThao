package vn.edu.hau.sporthub.ui.player;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class DurationTextTest {
    @Test
    public void splitsMinutesIntoHoursAndMinutes() {
        assertArrayEquals(new int[]{1, 30}, DurationText.parts(90));
        assertArrayEquals(new int[]{2, 0}, DurationText.parts(120));
        assertArrayEquals(new int[]{0, 30}, DurationText.parts(30));
    }
}
