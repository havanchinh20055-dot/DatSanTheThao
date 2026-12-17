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

    @Test
    public void compactShortensMillionsAndThousands() {
        assertEquals("950k", MoneyFormat.compact(950000));
        assertEquals("1,2tr", MoneyFormat.compact(1200000));
        assertEquals("15tr", MoneyFormat.compact(15000000));
        assertEquals("0", MoneyFormat.compact(0));
        assertEquals("500", MoneyFormat.compact(500));
    }

    @Test
    public void compactRoundsBeforeChoosingUnit() {
        assertEquals("1tr", MoneyFormat.compact(999_950));
        assertEquals("999,9k", MoneyFormat.compact(999_949));
        assertEquals("999", MoneyFormat.compact(999));
    }
}
