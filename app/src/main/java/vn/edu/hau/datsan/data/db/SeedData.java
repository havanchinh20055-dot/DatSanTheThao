package vn.edu.hau.datsan.data.db;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Random;

import vn.edu.hau.datsan.util.PasswordHasher;
import vn.edu.hau.datsan.util.PriceCalculator;
import vn.edu.hau.datsan.util.TimeRules;

/**
 * Dữ liệu mẫu: 2 chủ sân, 4 người chơi (mật khẩu 123456), 10 sân và lịch sử đặt sân
 * từ 90 ngày trước đến 6 ngày tới. Dùng seed cố định nên lần cài nào cũng ra cùng dữ liệu
 * (ngày tính tương đối so với ngày cài).
 */
public final class SeedData {
    public static final String DEMO_PASSWORD = "123456";
    private static final int DAYS_BACK = 90;
    private static final int DAYS_AHEAD = 6;

    private static final String[][] USERS = {
            // họ tên, sđt, email, vai trò
            {"Nguyễn Văn An", "0900000001", "an.chusan@datsan.vn", "OWNER"},
            {"Trần Thị Bình", "0900000002", "binh.chusan@datsan.vn", "OWNER"},
            {"Hà Văn Chính", "0911111111", "chinh@datsan.vn", "PLAYER"},
            {"Phạm Thu Trang", "0922222222", "trang@datsan.vn", "PLAYER"},
            {"Lê Đức Mạnh", "0933333333", "manh@datsan.vn", "PLAYER"},
            {"Vũ Hoàng Long", "0944444444", "long@datsan.vn", "PLAYER"},
    };

    /** chủ (1/2), tên, môn, loại sân, địa chỉ, quận, giá thường, giá vàng, tiện ích, sao, lượt đánh giá, mở. */
    private static final Object[][] COURTS = {
            {1, "Sân bóng Hoàng Mai · Sân 1", "FOOTBALL", "Sân 7 người", "12 Tam Trinh", "Hoàng Mai",
                    300000, 450000, "PARKING,LIGHTS,SHOWER,DRINKS", 4.7, 128, true},
            {1, "Sân bóng Hoàng Mai · Sân 2", "FOOTBALL", "Sân 5 người", "12 Tam Trinh", "Hoàng Mai",
                    250000, 350000, "PARKING,LIGHTS,DRINKS", 4.6, 96, true},
            {1, "Cầu lông Thăng Long · Sân A", "BADMINTON", "Sân đôi", "88 Trần Duy Hưng", "Cầu Giấy",
                    90000, 130000, "PARKING,LIGHTS,DRINKS,RENTAL,WIFI", 4.8, 210, true},
            {1, "Cầu lông Thăng Long · Sân B", "BADMINTON", "Sân đôi", "88 Trần Duy Hưng", "Cầu Giấy",
                    90000, 130000, "PARKING,LIGHTS,DRINKS,RENTAL,WIFI", 4.5, 87, true},
            {1, "Pickleball Hồ Tây", "PICKLEBALL", "Sân ngoài trời", "25 Quảng An", "Tây Hồ",
                    150000, 200000, "PARKING,LIGHTS,DRINKS,RENTAL", 4.9, 64, true},
            {2, "Tennis Mỹ Đình · Sân 1", "TENNIS", "Sân cứng", "Số 1 Lê Đức Thọ", "Nam Từ Liêm",
                    200000, 280000, "PARKING,LIGHTS,SHOWER,DRINKS", 4.6, 75, true},
            {2, "Tennis Mỹ Đình · Sân 2", "TENNIS", "Sân cứng", "Số 1 Lê Đức Thọ", "Nam Từ Liêm",
                    200000, 280000, "PARKING,LIGHTS,SHOWER,DRINKS", 4.4, 39, false},
            {2, "Sân bóng Đống Đa", "FOOTBALL", "Sân 5 người", "45 Chùa Bộc", "Đống Đa",
                    280000, 400000, "LIGHTS,SHOWER,DRINKS", 4.4, 152, true},
            {2, "Cầu lông Thanh Xuân", "BADMINTON", "Sân đơn", "230 Nguyễn Trãi", "Thanh Xuân",
                    80000, 120000, "PARKING,DRINKS,RENTAL", 4.3, 58, true},
            {2, "Pickleball Long Biên", "PICKLEBALL", "Sân trong nhà", "120 Nguyễn Văn Cừ", "Long Biên",
                    160000, 220000, "PARKING,LIGHTS,SHOWER,DRINKS,WIFI", 4.7, 41, true},
    };

    private SeedData() {
    }

    private static long millis(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static void populate(SQLiteDatabase db, LocalDate today) {
        Random rnd = new Random(2026);
        LocalDateTime now = today.equals(LocalDate.now()) ? LocalDateTime.now() : today.atTime(12, 0);
        long created = millis(today.minusDays(DAYS_BACK + 30).atTime(9, 0));

        long[] userIds = new long[USERS.length];
        for (int i = 0; i < USERS.length; i++) {
            String salt = PasswordHasher.newSalt();
            ContentValues v = new ContentValues();
            v.put("full_name", USERS[i][0]);
            v.put("phone", USERS[i][1]);
            v.put("email", USERS[i][2]);
            v.put("password_hash", PasswordHasher.hash(DEMO_PASSWORD, salt));
            v.put("password_salt", salt);
            v.put("role", USERS[i][3]);
            v.put("created_at", created);
            userIds[i] = db.insertOrThrow("users", null, v);
        }
        long[] players = {userIds[2], userIds[3], userIds[4], userIds[5]};

        int n = COURTS.length;
        long[] courtIds = new long[n];
        int[] normal = new int[n];
        int[] peak = new int[n];
        boolean[] open = new boolean[n];
        for (int i = 0; i < n; i++) {
            Object[] c = COURTS[i];
            normal[i] = (Integer) c[6];
            peak[i] = (Integer) c[7];
            open[i] = (Boolean) c[11];
            ContentValues v = new ContentValues();
            v.put("owner_id", userIds[(Integer) c[0] - 1]);
            v.put("name", (String) c[1]);
            v.put("sport", (String) c[2]);
            v.put("court_type", (String) c[3]);
            v.put("address", (String) c[4]);
            v.put("district", (String) c[5]);
            v.put("price_normal", normal[i]);
            v.put("price_peak", peak[i]);
            v.put("amenities", (String) c[8]);
            v.put("rating", (Double) c[9]);
            v.put("rating_count", (Integer) c[10]);
            v.put("is_open", open[i] ? 1 : 0);
            v.put("qr_token", String.format(Locale.ROOT, "%016x", rnd.nextLong()));
            v.put("created_at", created);
            courtIds[i] = db.insertOrThrow("courts", null, v);
        }

        SQLiteStatement insert = db.compileStatement("INSERT INTO bookings (court_id, user_id, date, start_hour,"
                + " end_hour, total_price, status, cancelled_by, created_at, checked_in_at, cancelled_at)"
                + " VALUES (?,?,?,?,?,?,?,?,?,?,?)");

        // Lượt dành cho tài khoản demo "Hà Văn Chính" để thử check-in và huỷ ngay.
        boolean[][] taken = new boolean[n][];
        int demoHour = Math.max(TimeRules.OPEN_HOUR, now.getHour());

        for (int day = -DAYS_BACK; day <= DAYS_AHEAD; day++) {
            LocalDate d = today.plusDays(day);
            boolean weekend = d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
            for (int ci = 0; ci < n; ci++) {
                taken[ci] = new boolean[TimeRules.CLOSE_HOUR + 1];
            }
            if (day == 0 && demoHour < TimeRules.CLOSE_HOUR) {
                put(insert, courtIds[0], players[0], d, demoHour, demoHour + 1, normal[0], peak[0],
                        "BOOKED", null, d, now, rnd);
                taken[0][demoHour] = true;
            }
            if (day == 1) {
                put(insert, courtIds[2], players[0], d, 18, 20, normal[2], peak[2], "BOOKED", null, d, now, rnd);
                taken[2][18] = true;
                taken[2][19] = true;
            }
            for (int ci = 0; ci < n; ci++) {
                if (!open[ci] && day >= 0) continue; // sân tạm đóng không có lượt mới
                int h = TimeRules.OPEN_HOUR;
                while (h < TimeRules.CLOSE_HOUR) {
                    double p = PriceCalculator.isPeakHour(h) ? 0.42 : (h < 9 ? 0.16 : 0.09);
                    if (weekend) p += 0.15;
                    double roll = rnd.nextDouble();
                    double lenRoll = rnd.nextDouble();
                    int userIdx = rnd.nextInt(players.length);
                    double statusRoll = rnd.nextDouble();
                    if (roll >= p || taken[ci][h]) {
                        h++;
                        continue;
                    }
                    int len = lenRoll < 0.68 ? 1 : (lenRoll < 0.94 ? 2 : 3);
                    int end = Math.min(h + len, TimeRules.CLOSE_HOUR);
                    for (int x = h; x < end; x++) {
                        if (taken[ci][x]) {
                            end = x;
                            break;
                        }
                    }
                    String status;
                    String cancelledBy = null;
                    boolean ended = TimeRules.hasEnded(d, end, now);
                    if (statusRoll < 0.07) {
                        status = "CANCELLED";
                        cancelledBy = "PLAYER";
                    } else if (statusRoll < 0.09) {
                        status = "CANCELLED";
                        cancelledBy = "OWNER";
                    } else if (ended) {
                        status = statusRoll < 0.86 ? "CHECKED_IN" : "BOOKED"; // BOOKED đã qua = vắng mặt
                    } else {
                        status = "BOOKED";
                    }
                    put(insert, courtIds[ci], players[userIdx], d, h, end, normal[ci], peak[ci], status,
                            cancelledBy, d, now, rnd);
                    if (!"CANCELLED".equals(status)) {
                        for (int x = h; x < end; x++) taken[ci][x] = true;
                    }
                    h = end;
                }
            }
        }
        insert.close();
    }

    private static void put(SQLiteStatement s, long courtId, long userId, LocalDate d, int start, int end,
                            int normal, int peak, String status, String cancelledBy, LocalDate day,
                            LocalDateTime now, Random rnd) {
        long createdAt = millis(day.minusDays(1 + rnd.nextInt(5)).atTime(8 + rnd.nextInt(12), rnd.nextInt(60)));
        s.clearBindings();
        s.bindLong(1, courtId);
        s.bindLong(2, userId);
        s.bindString(3, d.toString());
        s.bindLong(4, start);
        s.bindLong(5, end);
        s.bindLong(6, PriceCalculator.totalPrice(start, end, normal, peak));
        s.bindString(7, status);
        if (cancelledBy == null) s.bindNull(8);
        else s.bindString(8, cancelledBy);
        s.bindLong(9, createdAt);
        if ("CHECKED_IN".equals(status)) {
            s.bindLong(10, millis(d.atTime(start, 0).minusMinutes(rnd.nextInt(15))));
        } else {
            s.bindNull(10);
        }
        if ("CANCELLED".equals(status)) {
            s.bindLong(11, createdAt + 3_600_000L);
        } else {
            s.bindNull(11);
        }
        s.executeInsert();
    }
}
