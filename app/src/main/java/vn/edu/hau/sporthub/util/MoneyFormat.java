package vn.edu.hau.sporthub.util;

/** Định dạng tiền Việt: "1.250.000đ". */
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

    /** Tiền rút gọn cho nhãn biểu đồ: "500", "950k", "1,2tr", "15tr" (một chữ số thập phân, bỏ ",0"). */
    public static String compact(long vnd) {
        long abs = Math.abs(vnd);
        String sign = vnd < 0 ? "-" : "";
        // Chọn đơn vị theo giá trị sau khi làm tròn: 999.950 làm tròn thành 1000,0k nên phải viết "1tr".
        if (abs >= 1_000_000 || Math.round(abs * 10.0 / 1_000) >= 10_000) {
            return sign + oneDecimal(abs, 1_000_000) + "tr";
        }
        if (abs >= 1_000) {
            return sign + oneDecimal(abs, 1_000) + "k";
        }
        return sign + abs;
    }

    /** value / unit làm tròn một chữ số thập phân, dấu phẩy kiểu Việt, bỏ phần ",0". */
    private static String oneDecimal(long value, long unit) {
        long tenths = Math.round(value * 10.0 / unit);
        long whole = tenths / 10;
        long frac = tenths % 10;
        return frac == 0 ? Long.toString(whole) : whole + "," + frac;
    }
}
