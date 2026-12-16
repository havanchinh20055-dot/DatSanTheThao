package vn.edu.hau.datsan.util;

import static org.junit.Assert.*;

import org.junit.Test;

public class TextNormalizerTest {

    @Test
    public void normalizeRemovesAccentsCaseAndExtraSpaces() {
        assertEquals("hoang mai", TextNormalizer.normalize("  Hoàng   MAI "));
        assertEquals("dong da", TextNormalizer.normalize("Đống Đa"));
        assertEquals("cau long thang long", TextNormalizer.normalize("Cầu lông Thăng Long"));
        assertEquals("", TextNormalizer.normalize(null));
    }

    @Test
    public void phoneAcceptsSpacesDotsAndCountryCode() {
        assertEquals("0912345678", TextNormalizer.normalizePhone("+84 912 345 678"));
        assertEquals("0912345678", TextNormalizer.normalizePhone("0912.345.678"));
        assertEquals("0912345678", TextNormalizer.normalizePhone("84912345678"));
        assertTrue(TextNormalizer.isValidPhone("0912345678"));
        assertFalse(TextNormalizer.isValidPhone("091234567"));
        assertFalse(TextNormalizer.isValidPhone("1912345678"));
    }

    @Test
    public void emailIsTrimmedAndLowercased() {
        assertEquals("a@b.com", TextNormalizer.normalizeEmail(" A@B.Com "));
        assertTrue(TextNormalizer.isValidEmail("a@b.com"));
        assertFalse(TextNormalizer.isValidEmail("a@b"));
        assertFalse(TextNormalizer.isValidEmail("ab.com"));
    }
}
