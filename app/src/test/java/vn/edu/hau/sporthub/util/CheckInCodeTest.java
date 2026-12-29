package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CheckInCodeTest {
    @Test
    public void sameIdAlwaysGivesSameCode() {
        assertEquals(CheckInCode.of("abc123"), CheckInCode.of("abc123"));
        assertNotEquals(CheckInCode.of("abc123"), CheckInCode.of("abc124"));
    }

    @Test
    public void displayHasDashInTheMiddle() {
        String d = CheckInCode.display("abc123");
        assertEquals(7, d.length());
        assertEquals('-', d.charAt(3));
        assertEquals(CheckInCode.of("abc123"), d.replace("-", ""));
    }

    @Test
    public void codeUsesOnlyUnambiguousLetters() {
        for (int i = 0; i < 500; i++) {
            String c = CheckInCode.of("id" + i);
            assertEquals(CheckInCode.LENGTH, c.length());
            assertTrue(c, c.matches("[A-HJKMNP-Z2-9]{6}"));
        }
    }

    @Test
    public void normalizeAcceptsWhatPeoplePaste() {
        assertEquals("K7QM2P", CheckInCode.normalize("K7Q-M2P"));
        assertEquals("K7QM2P", CheckInCode.normalize("  k7q m2p\n"));
        assertEquals("K7QM2P", CheckInCode.normalize("k7q\u2013m2p"));
    }

    @Test
    public void normalizeRejectsWrongLengthOrLetters() {
        assertNull(CheckInCode.normalize(null));
        assertNull(CheckInCode.normalize(""));
        assertNull(CheckInCode.normalize("K7Q-M2"));
        assertNull(CheckInCode.normalize("K7Q-M2PX"));
        assertNull(CheckInCode.normalize("K0Q-M2P")); // số 0 không có trong bảng chữ
        assertNull(CheckInCode.normalize("K1Q-M2P"));
    }
}
