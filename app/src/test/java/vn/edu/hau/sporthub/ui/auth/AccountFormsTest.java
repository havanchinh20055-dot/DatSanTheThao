package vn.edu.hau.sporthub.ui.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;

import org.junit.Test;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.ui.auth.AccountForms.Field;

public class AccountFormsTest {
    @Test
    public void register_valid_hasNoErrors() {
        assertTrue(AccountForms.validateRegister("Hà Văn Chính", "a@b.vn", "0912345678",
                "123456", "123456", Role.PLAYER).isEmpty());
    }

    @Test
    public void register_allWrong_reportedInFieldOrder() {
        Map<Field, Integer> e = AccountForms.validateRegister(" ", "abc", "12", "123", "999", null);
        assertEquals(Arrays.asList(Field.NAME, Field.EMAIL, Field.PHONE, Field.PASSWORD, Field.CONFIRM, null),
                new ArrayList<>(e.keySet()));
        assertEquals(Integer.valueOf(R.string.err_password_short), e.get(Field.PASSWORD));
        assertEquals(Integer.valueOf(R.string.err_confirm_mismatch), e.get(Field.CONFIRM));
        assertEquals(Integer.valueOf(R.string.err_role_required), e.get(null));
    }

    @Test
    public void login_emptyFields_required() {
        Map<Field, Integer> e = AccountForms.validateLogin("", "");
        assertEquals(Integer.valueOf(R.string.err_email_required), e.get(Field.EMAIL));
        assertEquals(Integer.valueOf(R.string.err_password_required), e.get(Field.PASSWORD));
    }

    @Test
    public void login_doesNotCheckPasswordLength() {
        // Tài khoản cũ có thể có mật khẩu ngắn; để Firebase quyết định.
        assertTrue(AccountForms.validateLogin("a@b.vn", "1").isEmpty());
    }

    @Test
    public void changePasswordValidOnlyWhenAllRulesPass() {
        assertTrue(AccountForms.validateChangePassword("123456", "abcdef", "abcdef").isEmpty());
    }

    @Test
    public void changePasswordReportsEachField() {
        Map<Field, Integer> e = AccountForms.validateChangePassword("", "abc", "abd");
        assertEquals(Integer.valueOf(R.string.err_password_required), e.get(Field.CURRENT));
        assertEquals(Integer.valueOf(R.string.err_password_short), e.get(Field.PASSWORD));
        assertEquals(Integer.valueOf(R.string.err_confirm_mismatch), e.get(Field.CONFIRM));
        assertEquals(Integer.valueOf(R.string.err_password_required),
                AccountForms.validateChangePassword("123456", "", "").get(Field.PASSWORD));
    }

    @Test
    public void changePasswordRejectsSamePassword() {
        assertEquals(Integer.valueOf(R.string.err_password_same),
                AccountForms.validateChangePassword("123456", "123456", "123456").get(Field.PASSWORD));
    }

    @Test
    public void venueNeedsNameAddressAndPhone() {
        Map<Field, Integer> ok = AccountForms.validateVenue(new java.util.LinkedHashMap<>(),
                "Sân bóng Cầu Giấy", "12 Trần Thái Tông", "0912 345 678");
        assertTrue(ok.isEmpty());
        Map<Field, Integer> e = AccountForms.validateVenue(new java.util.LinkedHashMap<>(), " ", "", "123");
        assertEquals(Integer.valueOf(R.string.err_venue_name_required), e.get(Field.VENUE_NAME));
        assertEquals(Integer.valueOf(R.string.err_venue_address_required), e.get(Field.VENUE_ADDRESS));
        assertEquals(Integer.valueOf(R.string.err_phone_invalid), e.get(Field.VENUE_PHONE));
    }
}
