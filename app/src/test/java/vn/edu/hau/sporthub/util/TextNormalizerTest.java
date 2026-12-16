package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TextNormalizerTest {
    @Test
    public void normalizesEmailAndPhone() {
        assertEquals("an@sporthub.test", TextNormalizer.normalizeEmail("  An@SportHub.TEST "));
        assertEquals("0912345678", TextNormalizer.normalizePhone("+84 912 345 678"));
        assertEquals("0912345678", TextNormalizer.normalizePhone("0912.345.678"));
        assertTrue(TextNormalizer.isValidPhone("0912345678"));
        assertFalse(TextNormalizer.isValidPhone("091234567"));   // 9 số
        assertFalse(TextNormalizer.isValidPhone("1912345678"));  // không bắt đầu bằng 0
    }

    @Test
    public void normalizeStripsVietnameseMarks() {
        assertEquals("san cau long duc giang", TextNormalizer.normalize("  Sân  Cầu LÔNG Đức Giang "));
        assertEquals("", TextNormalizer.normalize(null));
    }
}
