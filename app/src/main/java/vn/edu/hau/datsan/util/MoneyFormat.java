package vn.edu.hau.datsan.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Định dạng tiền Việt: "1.250.000đ" và dạng gọn "950k", "18,2tr", "1,2 tỷ". */
public final class MoneyFormat {
    private MoneyFormat() {
    }

    public static String full(long vnd) {
        String sign = vnd < 0 ? "-" : "";
        String digits = Long.toString(Math.abs(vnd));
        StringBuilder sb = new StringBuilder();
        int lead = digits.length() % 3;
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (i - lead) % 3 == 0) {
                sb.append('.');
            }
            sb.append(digits.charAt(i));
        }
        return sign + sb + "đ";
    }

    public static String compact(long vnd) {
        long abs = Math.abs(vnd);
        String sign = vnd < 0 ? "-" : "";
        if (abs >= 1_000_000_000L) {
            return sign + oneDecimal(abs, 1_000_000_000L) + " tỷ";
        }
        if (abs >= 1_000_000L) {
            return sign + oneDecimal(abs, 1_000_000L) + "tr";
        }
        if (abs >= 1_000L) {
            return sign + oneDecimal(abs, 1_000L) + "k";
        }
        return sign + abs;
    }

    /** Chia và làm tròn 1 chữ số thập phân, dùng dấu phẩy, bỏ ",0". */
    private static String oneDecimal(long value, long unit) {
        BigDecimal v = BigDecimal.valueOf(value)
                .divide(BigDecimal.valueOf(unit), 1, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        return v.toPlainString().replace('.', ',');
    }
}
