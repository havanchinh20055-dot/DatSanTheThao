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
}
