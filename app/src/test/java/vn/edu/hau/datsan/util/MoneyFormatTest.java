package vn.edu.hau.datsan.util;

import static org.junit.Assert.*;

import org.junit.Test;

public class MoneyFormatTest {

    @Test
    public void fullUsesDotsAndDongSign() {
        assertEquals("1.250.000đ", MoneyFormat.full(1250000));
        assertEquals("0đ", MoneyFormat.full(0));
        assertEquals("98.000đ", MoneyFormat.full(98000));
    }

    @Test
    public void compactShortensLargeAmounts() {
        assertEquals("950k", MoneyFormat.compact(950000));
        assertEquals("18,2tr", MoneyFormat.compact(18200000));
        assertEquals("2tr", MoneyFormat.compact(2000000));
        assertEquals("1,2 tỷ", MoneyFormat.compact(1200000000));
        assertEquals("0", MoneyFormat.compact(0));
    }
}
