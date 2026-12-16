package vn.edu.hau.datsan.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Chuẩn hoá chữ tiếng Việt cho tìm kiếm, số điện thoại và email. */
public final class TextNormalizer {
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final Pattern PHONE_JUNK = Pattern.compile("[\\s.\\-()]");
    private static final Pattern PHONE = Pattern.compile("0\\d{9}");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private TextNormalizer() {
    }

    /** Chữ thường, bỏ dấu, đ→d, gộp khoảng trắng; null → "". */
    public static String normalize(String s) {
        if (s == null) {
            return "";
        }
        String lower = s.toLowerCase(Locale.ROOT).replace('đ', 'd');
        String noMarks = MARKS.matcher(Normalizer.normalize(lower, Normalizer.Form.NFD)).replaceAll("");
        return SPACES.matcher(noMarks).replaceAll(" ").trim();
    }

    public static String normalizePhone(String s) {
        if (s == null) {
            return "";
        }
        String p = PHONE_JUNK.matcher(s).replaceAll("");
        if (p.startsWith("+84")) {
            p = "0" + p.substring(3);
        } else if (p.startsWith("84") && p.length() == 11) {
            p = "0" + p.substring(2);
        }
        return p;
    }

    public static String normalizeEmail(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isValidPhone(String normalized) {
        return normalized != null && PHONE.matcher(normalized).matches();
    }

    public static boolean isValidEmail(String s) {
        return s != null && EMAIL.matcher(s).matches();
    }
}
