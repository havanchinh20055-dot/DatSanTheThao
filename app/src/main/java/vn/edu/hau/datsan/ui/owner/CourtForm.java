package vn.edu.hau.datsan.ui.owner;

import java.util.LinkedHashMap;
import java.util.Map;

import vn.edu.hau.datsan.data.model.Sport;

/** Kiểm tra form thêm/sửa sân (spec §6.4). Không phụ thuộc Android. */
public final class CourtForm {
    public enum Field { NAME, SPORT, TYPE, ADDRESS, DISTRICT, PRICE_NORMAL, PRICE_PEAK }

    public enum Error { REQUIRED, TOO_LONG, INVALID_PRICE, TOO_HIGH, PEAK_BELOW_NORMAL }

    public static final int NAME_MAX = 60;
    /** Giá tối đa một giờ: 10.000.000đ (chặn gõ thừa số 0). */
    public static final int PRICE_MAX = 10_000_000;

    private CourtForm() {
    }

    /** Lỗi theo thứ tự các ô trên form (ô lỗi đầu tiên được focus). Rỗng nghĩa là hợp lệ. */
    public static Map<Field, Error> validate(String name, Sport sport, String type, String address,
                                             String district, String normal, String peak) {
        Map<Field, Error> e = new LinkedHashMap<>();
        if (blank(name)) e.put(Field.NAME, Error.REQUIRED);
        else if (name.trim().length() > NAME_MAX) e.put(Field.NAME, Error.TOO_LONG);
        if (sport == null) e.put(Field.SPORT, Error.REQUIRED);
        if (blank(type)) e.put(Field.TYPE, Error.REQUIRED);
        if (blank(address)) e.put(Field.ADDRESS, Error.REQUIRED);
        if (blank(district)) e.put(Field.DISTRICT, Error.REQUIRED);
        Error normalErr = priceError(normal);
        Error peakErr = priceError(peak);
        if (normalErr != null) e.put(Field.PRICE_NORMAL, normalErr);
        if (peakErr != null) {
            e.put(Field.PRICE_PEAK, peakErr);
        } else if (normalErr == null && parsePrice(peak) < parsePrice(normal)) {
            e.put(Field.PRICE_PEAK, Error.PEAK_BELOW_NORMAL);
        }
        return e;
    }

    private static Error priceError(String s) {
        if (blank(s)) return Error.REQUIRED;
        Integer v = parsePrice(s);
        if (v == null || v <= 0) return Error.INVALID_PRICE;
        if (v > PRICE_MAX) return Error.TOO_HIGH;
        return null;
    }

    /** "250.000", "250 000đ", "1,500,000" → số; null nếu rỗng, có ký tự lạ hoặc quá dài. */
    public static Integer parsePrice(String s) {
        if (s == null) return null;
        String digits = s.replaceAll("[\\s.,đĐ]", "");
        if (digits.isEmpty() || digits.length() > 9 || !digits.matches("\\d+")) return null;
        return Integer.parseInt(digits);
    }

    /** Bỏ ký tự không phải số và số 0 ở đầu, rồi chèn dấu chấm mỗi 3 chữ số: "250000" → "250.000". */
    public static String groupDigits(String s) {
        String digits = s.replaceAll("\\D", "").replaceFirst("^0+(?=\\d)", "");
        StringBuilder sb = new StringBuilder();
        int n = digits.length();
        for (int i = 0; i < n; i++) {
            if (i > 0 && (n - i) % 3 == 0) sb.append('.');
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    private static boolean blank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
