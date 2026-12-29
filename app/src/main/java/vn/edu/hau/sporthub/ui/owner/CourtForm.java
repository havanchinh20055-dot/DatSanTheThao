package vn.edu.hau.sporthub.ui.owner;

import androidx.annotation.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.util.BookingRules;

/** Kiểm tra form thêm/sửa sân. Lớp thuần Java, có unit test. Kết quả: ô → id chuỗi lỗi, theo thứ tự trên form. */
public final class CourtForm {
    public enum Field { NAME, SPORT, ADDRESS, PRICE, HOURS, IMAGE_URL }

    public static final int NAME_MAX = 60;

    /** Khớp giới hạn trong firestore.rules. */

    public static final int ADDRESS_MAX = 200;

    public static final int IMAGE_URL_MAX = 1000;
    /** Giá tối đa một giờ: 10.000.000đ (chặn gõ thừa số 0). */
    public static final long PRICE_MAX = 10_000_000L;

    private CourtForm() {
    }

    public static Map<Field, Integer> validate(String name, @Nullable Sport sport, String address, String price,
                                               int openMinute, int closeMinute, String imageUrl) {
        Map<Field, Integer> e = new LinkedHashMap<>();
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) {
            e.put(Field.NAME, R.string.err_court_name_required);
        } else if (n.length() > NAME_MAX) {
            e.put(Field.NAME, R.string.err_court_name_too_long);
        }
        if (sport == null) {
            e.put(Field.SPORT, R.string.err_sport_required);
        }
        if (address == null || address.trim().isEmpty()) {
            e.put(Field.ADDRESS, R.string.err_address_required);
        } else if (address.trim().length() > ADDRESS_MAX) {
            e.put(Field.ADDRESS, R.string.err_address_too_long);
        }
        Long p = parsePrice(price);
        if (p == null || p <= 0 || p > PRICE_MAX) {
            e.put(Field.PRICE, R.string.err_price_invalid);
        }
        if (!validHours(openMinute, closeMinute)) {
            e.put(Field.HOURS, R.string.err_hours_invalid);
        }
        String url = imageUrl == null ? "" : imageUrl.trim();
        if (!url.isEmpty() && (url.length() > IMAGE_URL_MAX
                || (!url.startsWith("http://") && !url.startsWith("https://")))) {
            e.put(Field.IMAGE_URL, R.string.err_image_url_invalid);
        }
        return e;
    }

    /** Tròn giờ, trong khung 06:00 – 22:00 của hệ thống (BookingRules.validOpenHours, khớp firestore.rules). */
    private static boolean validHours(int open, int close) {
        return BookingRules.validOpenHours(open, close);
    }

    /** "250.000", "250 000đ", "1,500,000" → số; null nếu rỗng, có ký tự lạ hoặc quá dài. */
    @Nullable
    public static Long parsePrice(String s) {
        if (s == null) {
            return null;
        }
        String digits = s.replaceAll("[\\s.,đĐ]", "");
        if (digits.isEmpty() || digits.length() > 9 || !digits.matches("\\d+")) {
            return null;
        }
        return Long.parseLong(digits);
    }

    /** Chèn dấu chấm mỗi 3 chữ số khi gõ giá: "250000" → "250.000". */
    public static String groupDigits(String s) {
        String digits = s.replaceAll("\\D", "").replaceFirst("^0+(?=\\d)", "");
        StringBuilder sb = new StringBuilder();
        int n = digits.length();
        for (int i = 0; i < n; i++) {
            if (i > 0 && (n - i) % 3 == 0) {
                sb.append('.');
            }
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }
}
