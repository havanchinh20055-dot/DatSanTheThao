package vn.edu.hau.datsan.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Map;

import vn.edu.hau.datsan.ui.common.AccountForms.Error;
import vn.edu.hau.datsan.ui.common.AccountForms.Field;

public class AccountFormsTest {
    @Test
    public void profile_valid_hasNoErrors() {
        assertTrue(AccountForms.validateProfile("Hà Văn Chính", "0911 111 111").isEmpty());
    }

    @Test
    public void profile_emptyNameAndBadPhone_reportedInFieldOrder() {
        Map<Field, Error> e = AccountForms.validateProfile("   ", "12345");
        assertEquals(Arrays.asList(Field.NAME, Field.PHONE), Arrays.asList(e.keySet().toArray()));
        assertEquals(Error.REQUIRED, e.get(Field.NAME));
        assertEquals(Error.INVALID_PHONE, e.get(Field.PHONE));
    }

    @Test
    public void profile_nameTooLong() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < AccountForms.NAME_MAX + 1; i++) sb.append('a');
        assertEquals(Error.TOO_LONG, AccountForms.validateProfile(sb.toString(), "0911111111").get(Field.NAME));
    }

    @Test
    public void password_valid_hasNoErrors() {
        assertTrue(AccountForms.validatePassword("123456", "matkhau1", "matkhau1").isEmpty());
    }

    @Test
    public void password_allMissing() {
        Map<Field, Error> e = AccountForms.validatePassword("", "", "");
        assertEquals(Error.REQUIRED, e.get(Field.CURRENT));
        assertEquals(Error.TOO_SHORT, e.get(Field.NEW));
        assertEquals(Error.REQUIRED, e.get(Field.CONFIRM));
    }

    @Test
    public void password_mismatchAndSameAsOld() {
        assertEquals(Error.MISMATCH, AccountForms.validatePassword("123456", "abcdef", "abcdeg").get(Field.CONFIRM));
        assertEquals(Error.SAME_AS_OLD, AccountForms.validatePassword("123456", "123456", "123456").get(Field.NEW));
    }
}
