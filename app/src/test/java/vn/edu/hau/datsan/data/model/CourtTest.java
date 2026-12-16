package vn.edu.hau.datsan.data.model;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CourtTest {
    @Test
    public void newCourtWithoutReviews_hasNoRatings() {
        Court c = new Court();
        c.rating = 0;
        c.ratingCount = 0;
        assertFalse(c.hasRatings());
    }

    @Test
    public void courtWithReviews_hasRatings() {
        Court c = new Court();
        c.rating = 4.9;
        c.ratingCount = 64;
        assertTrue(c.hasRatings());
    }
}
