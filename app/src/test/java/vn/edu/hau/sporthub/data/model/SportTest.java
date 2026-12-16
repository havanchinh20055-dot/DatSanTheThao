package vn.edu.hau.sporthub.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class SportTest {
    @Test
    public void roundTripsKeys() {
        assertEquals(Sport.PICKLEBALL, Sport.fromKey("pickleball"));
        assertEquals("tennis", Sport.TENNIS.key());
        assertNull(Sport.fromKey("golf"));
        assertNull(Sport.fromKey(null));
    }
}
