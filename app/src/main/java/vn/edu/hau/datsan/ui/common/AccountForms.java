package vn.edu.hau.datsan.ui.common;

import java.util.LinkedHashMap;
import java.util.Map;

import vn.edu.hau.datsan.util.TextNormalizer;

/** Kiểm tra form Sửa hồ sơ và Đổi mật khẩu. Không phụ thuộc Android; lỗi trả theo thứ tự ô trên màn. */
public final class AccountForms {
    public enum Field { NAME, PHONE, CURRENT, NEW, CONFIRM }

    public enum Error { REQUIRED, TOO_LONG, INVALID_PHONE, TOO_SHORT, MISMATCH, SAME_AS_OLD }

    public static final int NAME_MAX = 50;
    public static final int PASSWORD_MIN = 6;

    private AccountForms() {
    }

    public static Map<Field, Error> validateProfile(String fullName, String phone) {
        Map<Field, Error> out = new LinkedHashMap<>();
        String n = fullName == null ? "" : fullName.trim();
        if (n.isEmpty()) out.put(Field.NAME, Error.REQUIRED);
        else if (n.length() > NAME_MAX) out.put(Field.NAME, Error.TOO_LONG);
        if (!TextNormalizer.isValidPhone(TextNormalizer.normalizePhone(phone == null ? "" : phone))) {
            out.put(Field.PHONE, Error.INVALID_PHONE);
        }
        return out;
    }

    public static Map<Field, Error> validatePassword(String current, String next, String confirm) {
        Map<Field, Error> out = new LinkedHashMap<>();
        if (current == null || current.isEmpty()) out.put(Field.CURRENT, Error.REQUIRED);
        if (next == null || next.length() < PASSWORD_MIN) out.put(Field.NEW, Error.TOO_SHORT);
        else if (next.equals(current)) out.put(Field.NEW, Error.SAME_AS_OLD);
        if (confirm == null || confirm.isEmpty()) out.put(Field.CONFIRM, Error.REQUIRED);
        else if (!confirm.equals(next)) out.put(Field.CONFIRM, Error.MISMATCH);
        return out;
    }
}
