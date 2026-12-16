package vn.edu.hau.datsan.util;

/** Nội dung mã QR dán tại sân: {@code DATSAN|COURT|<id>|<token>}. */
public final class QrPayload {
    private static final String PREFIX = "DATSAN";
    private static final String TYPE = "COURT";

    public final long courtId;
    public final String token;

    private QrPayload(long courtId, String token) {
        this.courtId = courtId;
        this.token = token;
    }

    public static String encode(long courtId, String token) {
        return PREFIX + "|" + TYPE + "|" + courtId + "|" + token;
    }

    /** @return null nếu chuỗi không đúng định dạng. */
    public static QrPayload parse(String raw) {
        if (raw == null) {
            return null;
        }
        String[] parts = raw.trim().split("\\|", -1);
        if (parts.length != 4 || !PREFIX.equals(parts[0]) || !TYPE.equals(parts[1])) {
            return null;
        }
        long id;
        try {
            id = Long.parseLong(parts[2]);
        } catch (NumberFormatException e) {
            return null;
        }
        String token = parts[3];
        if (id <= 0 || token.isEmpty()) {
            return null;
        }
        return new QrPayload(id, token);
    }
}
