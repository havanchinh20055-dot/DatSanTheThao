package vn.edu.hau.sporthub.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MoneyFormatTest {
    @Test
    public void formatsVnd() {
        assertEquals("250.000đ", MoneyFormat.full(250_000));
        assertEquals("1.250.000đ", MoneyFormat.full(1_250_000));
        assertEquals("0đ", MoneyFormat.full(0));
    }
}
