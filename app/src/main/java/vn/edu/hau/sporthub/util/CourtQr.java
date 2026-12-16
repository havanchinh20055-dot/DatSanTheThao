package vn.edu.hau.sporthub.util;

import java.nio.charset.StandardCharsets;

/** Nội dung mã QR dán tại sân: "SPORTHUB:COURT:{courtId}" (Kế hoạch 7.3). */
public final class CourtQr {
    public static final String PREFIX = "SPORTHUB:COURT:";
    private static final int MAX_ID_BYTES = 1500;

    private CourtQr() {
    }

    public static String encode(String courtId) {
        return PREFIX + courtId;
    }

    /**
     * Id sân trong mã, hoặc null nếu mã không phải của SportHub. Id của Firestore không có "/" và
     * không có khoảng trắng, nên gặp các ký tự đó thì coi là mã lạ (tránh đọc nhầm đường dẫn).
     */
    public static String parse(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (!s.startsWith(PREFIX)) {
            return null;
        }
        String id = s.substring(PREFIX.length());
        // Firestore không cho id "." hoặc "..", id dạng __...__ và id dài quá 1500 byte: mã như vậy không thể là
        // của một sân thật, và nếu đem đi đọc thì Firestore báo lỗi chung chung thay vì "mã không hợp lệ".
        if (id.isEmpty() || id.indexOf('/') >= 0 || id.equals(".") || id.equals("..")
                || (id.length() >= 4 && id.startsWith("__") && id.endsWith("__"))
                || id.getBytes(StandardCharsets.UTF_8).length > MAX_ID_BYTES) {
            return null;
        }
        for (int i = 0; i < id.length(); i++) {
            if (Character.isWhitespace(id.charAt(i))) {
                return null;
            }
        }
        return id;
    }
}
