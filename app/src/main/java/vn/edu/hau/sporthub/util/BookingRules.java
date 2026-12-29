package vn.edu.hau.sporthub.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;

/**
 * Các quy tắc thời gian và tiền của việc đặt sân (spec mục 7). Khoảng giờ luôn là nửa mở [start, end),
 * tính bằng phút trong ngày. Lớp thuần Java, có unit test.
 */
public final class BookingRules {
    /** Mỗi khung giờ dài đúng 1 tiếng và bắt đầu tròn giờ (06:00 – 07:00, 07:00 – 08:00, …). */
    public static final int SLOT_MINUTES = 60;
    /** Đặt tối thiểu một khung. */
    public static final int MIN_BOOKING_MINUTES = SLOT_MINUTES;
    /** Quy định chung của hệ thống: sân chỉ được mở trong khoảng 06:00 – 22:00. */
    public static final int OPEN_EARLIEST = 6 * 60;
    public static final int CLOSE_LATEST = 22 * 60;
    /** Hôm nay + 6 ngày, khớp thanh ngày ngang 7 ngày. */
    public static final int BOOKING_DAYS = 7;
    /** Chỉ hủy khi còn hơn chừng này phút trước giờ chơi. */
    public static final int CANCEL_BEFORE_MINUTES = 60;
    /**
     * Check-in được từ chừng này phút trước giờ bắt đầu: 1 tiếng, trùng mốc hết hạn hủy (CANCEL_BEFORE_MINUTES),
     * nên một lượt luôn ở đúng một trong hai trạng thái "còn hủy được" hoặc "đã check-in được".
     */
    public static final int CHECK_IN_EARLY_MINUTES = 60;

    private BookingRules() {
    }

    /** Thời điểm của phút minute trong ngày d; 1440 là 00:00 ngày hôm sau. */
    public static LocalDateTime at(LocalDate d, int minute) {
        return d.atStartOfDay().plusMinutes(minute);
    }

    /** Ô coi như đã qua kể từ lúc nó bắt đầu. */
    public static boolean isPast(LocalDate d, int minute, LocalDateTime now) {
        return !now.isBefore(at(d, minute));
    }

    public static List<LocalDate> bookableDays(LocalDate today) {
        List<LocalDate> days = new ArrayList<>();
        for (int i = 0; i < BOOKING_DAYS; i++) {
            days.add(today.plusDays(i));
        }
        return days;
    }

    /** Đủ điều kiện đặt: trong 7 ngày, tròn giờ, trong giờ mở cửa, tối thiểu một khung, chưa bắt đầu. */
    public static boolean isBookable(LocalDate d, int start, int end, int open, int close, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        if (d.isBefore(today) || !d.isBefore(today.plusDays(BOOKING_DAYS))) {
            return false;
        }
        if (start % SLOT_MINUTES != 0 || end % SLOT_MINUTES != 0) {
            return false;
        }
        if (start < open || end > close || end - start < MIN_BOOKING_MINUTES) {
            return false;
        }
        return !isPast(d, start, now);
    }

    /** Hủy được khi còn BOOKED và còn hơn 60 phút nữa mới tới giờ chơi. */
    public static boolean canCancel(Booking b, LocalDateTime now) {
        return BookingStatus.BOOKED.name().equals(b.status)
                && now.isBefore(at(b.localDate(), b.startMinute).minusMinutes(CANCEL_BEFORE_MINUTES));
    }

    /** Check-in được khi còn BOOKED và now trong [start − 1 tiếng, end) của đúng ngày đặt. */
    public static boolean canCheckIn(Booking b, LocalDateTime now) {
        return BookingStatus.BOOKED.name().equals(b.status)
                && !now.isBefore(checkInOpensAt(b))
                && !hasEnded(b, now);
    }

    public static LocalDateTime checkInOpensAt(Booking b) {
        return at(b.localDate(), b.startMinute).minusMinutes(CHECK_IN_EARLY_MINUTES);
    }

    public static boolean hasEnded(Booking b, LocalDateTime now) {
        return !now.isBefore(at(b.localDate(), b.endMinute));
    }

    /** Tổng tiền = giá mỗi giờ × số phút / 60, làm tròn đến đồng. */
    public static long totalPrice(long pricePerHour, int minutes) {
        return Math.round(pricePerHour * minutes / 60.0);
    }

    /** Phút bắt đầu của mọi khung trong [start, end): start, start+60, …, end−60. */
    public static List<Integer> slotMinutes(int start, int end) {
        List<Integer> out = new ArrayList<>();
        for (int m = start; m < end; m += SLOT_MINUTES) {
            out.add(m);
        }
        return out;
    }

    /**
     * Các khung hiện trên lưới của một sân: chỉ những khung tròn giờ nằm trọn trong giờ mở cửa. Sân cũ còn
     * giờ lẻ (mở 05:30, đóng 21:30) thì khung đầu là 06:00 – 07:00 và khung cuối là 20:00 – 21:00,
     * không sinh ra khung lệch như 05:30 – 06:30.
     */
    public static List<Integer> gridMinutes(int open, int close) {
        int first = (open + SLOT_MINUTES - 1) / SLOT_MINUTES * SLOT_MINUTES;
        int last = close / SLOT_MINUTES * SLOT_MINUTES;
        return slotMinutes(first, Math.max(first, last));
    }

    /** Giờ mở/đóng cửa hợp lệ: tròn giờ, trong 06:00 – 22:00, mở ít nhất một khung. */
    public static boolean validOpenHours(int open, int close) {
        return open >= OPEN_EARLIEST && close <= CLOSE_LATEST && open % SLOT_MINUTES == 0
                && close % SLOT_MINUTES == 0 && close - open >= SLOT_MINUTES;
    }

    /**
     * Đưa giờ mở/đóng cửa cũ về giờ hợp lệ gần nhất: mở làm tròn lên, đóng làm tròn xuống, kẹp vào
     * 06:00 – 22:00 (05:30 – 23:00 → 06:00 – 22:00). Còn không đủ một khung thì trả về cả ngày 06:00 – 22:00.
     */
    public static int[] normalizeOpenHours(int open, int close) {
        int o = Math.max(OPEN_EARLIEST, (open + SLOT_MINUTES - 1) / SLOT_MINUTES * SLOT_MINUTES);
        int c = Math.min(CLOSE_LATEST, close / SLOT_MINUTES * SLOT_MINUTES);
        return c - o >= SLOT_MINUTES ? new int[]{o, c} : new int[]{OPEN_EARLIEST, CLOSE_LATEST};
    }

    /** Id tài liệu ô: "{courtId}_{date}_{minute}" (Kế hoạch 6.1). */
    public static String slotId(String courtId, String date, int minute) {
        return courtId + "_" + date + "_" + minute;
    }
}
