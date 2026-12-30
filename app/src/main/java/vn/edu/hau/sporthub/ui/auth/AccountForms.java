package vn.edu.hau.sporthub.ui.auth;

import java.util.LinkedHashMap;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.util.TextNormalizer;

/**
 * Kiểm tra form tài khoản. Lớp thuần Java (không cần Android) nên có unit test.
 * Kết quả là map ô → id chuỗi lỗi, theo đúng thứ tự các ô trên màn; map rỗng là hợp lệ.
 * Lỗi vai trò dùng key null vì vai trò không phải ô nhập.
 */
public final class AccountForms {
    public enum Field { NAME, EMAIL, PHONE, CURRENT, PASSWORD, CONFIRM, VENUE_NAME, VENUE_ADDRESS, VENUE_PHONE }

    static final int NAME_MAX = 50;
    /** Khớp validOwnerProfile trong firestore.rules. */
    static final int VENUE_NAME_MAX = 80;
    static final int VENUE_ADDRESS_MAX = 200;
    /** Firebase Authentication yêu cầu mật khẩu tối thiểu 6 ký tự. */
    static final int PASSWORD_MIN = 6;

    private AccountForms() {
    }

    public static Map<Field, Integer> validateRegister(String name, String email, String phone,
                                                      String password, String confirm, Role role) {
        Map<Field, Integer> errors = new LinkedHashMap<>();
        checkName(errors, name);
        int emailError = validateEmail(email);
        if (emailError != 0) {
            errors.put(Field.EMAIL, emailError);
        }
        checkPhone(errors, phone);
        if (password == null || password.isEmpty()) {
            errors.put(Field.PASSWORD, R.string.err_password_required);
        } else if (password.length() < PASSWORD_MIN) {
            errors.put(Field.PASSWORD, R.string.err_password_short);
        }
        if (confirm == null || !confirm.equals(password)) {
            errors.put(Field.CONFIRM, R.string.err_confirm_mismatch);
        }
        checkRole(errors, role);
        return errors;
    }

    /** Đăng nhập không kiểm tra độ dài mật khẩu: để Firebase quyết định. */
    public static Map<Field, Integer> validateLogin(String email, String password) {
        Map<Field, Integer> errors = new LinkedHashMap<>();
        int emailError = validateEmail(email);
        if (emailError != 0) {
            errors.put(Field.EMAIL, emailError);
        }
        if (password == null || password.isEmpty()) {
            errors.put(Field.PASSWORD, R.string.err_password_required);
        }
        return errors;
    }

    /** Trả 0 nếu hợp lệ, ngược lại là id chuỗi lỗi. */
    public static int validateEmail(String email) {
        String e = TextNormalizer.normalizeEmail(email);
        if (e.isEmpty()) {
            return R.string.err_email_required;
        }
        return TextNormalizer.isValidEmail(e) ? 0 : R.string.err_email_invalid;
    }

    /** Dùng ở bước "Hoàn tất hồ sơ": chỉ tên, SĐT và vai trò. */
    public static Map<Field, Integer> validateProfile(String name, String phone, Role role) {
        Map<Field, Integer> errors = new LinkedHashMap<>();
        checkName(errors, name);
        checkPhone(errors, phone);
        checkRole(errors, role);
        return errors;
    }

    /**
     * Thông tin cụm sân của chủ sân (đăng ký, hoặc sửa và gửi lại khi bị từ chối): tên 1–80 ký tự,
     * địa chỉ 1–200 ký tự, SĐT dạng 0xxxxxxxxx. Thêm lỗi vào errors (giữ thứ tự các ô trên màn).
     */
    public static Map<Field, Integer> validateVenue(Map<Field, Integer> errors, String venueName, String address,
                                                    String phone) {
        String n = venueName == null ? "" : venueName.trim();
        if (n.isEmpty()) {
            errors.put(Field.VENUE_NAME, R.string.err_venue_name_required);
        } else if (n.length() > VENUE_NAME_MAX) {
            errors.put(Field.VENUE_NAME, R.string.err_venue_name_too_long);
        }
        String a = address == null ? "" : address.trim();
        if (a.isEmpty()) {
            errors.put(Field.VENUE_ADDRESS, R.string.err_venue_address_required);
        } else if (a.length() > VENUE_ADDRESS_MAX) {
            errors.put(Field.VENUE_ADDRESS, R.string.err_venue_address_too_long);
        }
        if (!TextNormalizer.isValidPhone(TextNormalizer.normalizePhone(phone))) {
            errors.put(Field.VENUE_PHONE, R.string.err_phone_invalid);
        }
        return errors;
    }

    /** Đổi mật khẩu: mật khẩu hiện tại (để xác thực lại), mật khẩu mới ≥ 6 ký tự và khác mật khẩu cũ, nhập lại khớp. */
    public static Map<Field, Integer> validateChangePassword(String current, String next, String confirm) {
        Map<Field, Integer> errors = new LinkedHashMap<>();
        if (current == null || current.isEmpty()) {
            errors.put(Field.CURRENT, R.string.err_password_required);
        }
        if (next == null || next.isEmpty()) {
            errors.put(Field.PASSWORD, R.string.err_password_required);
        } else if (next.length() < PASSWORD_MIN) {
            errors.put(Field.PASSWORD, R.string.err_password_short);
        } else if (next.equals(current)) {
            errors.put(Field.PASSWORD, R.string.err_password_same);
        }
        if (confirm == null || !confirm.equals(next)) {
            errors.put(Field.CONFIRM, R.string.err_confirm_mismatch);
        }
        return errors;
    }

    private static void checkName(Map<Field, Integer> errors, String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) {
            errors.put(Field.NAME, R.string.err_name_required);
        } else if (n.length() > NAME_MAX) {
            errors.put(Field.NAME, R.string.err_name_too_long);
        }
    }

    private static void checkPhone(Map<Field, Integer> errors, String phone) {
        if (!TextNormalizer.isValidPhone(TextNormalizer.normalizePhone(phone))) {
            errors.put(Field.PHONE, R.string.err_phone_invalid);
        }
    }

    private static void checkRole(Map<Field, Integer> errors, Role role) {
        if (role == null) {
            errors.put(null, R.string.err_role_required);
        }
    }
}
