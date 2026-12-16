package vn.edu.hau.datsan.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Các quy tắc thời gian của việc đặt sân. Khoảng giờ luôn là nửa mở [start, end). */
public final class TimeRules {
    public static final int OPEN_HOUR = 6;
    public static final int CLOSE_HOUR = 23;
    public static final int CANCEL_MIN_HOURS = 2;
    public static final int CHECKIN_EARLY_MINUTES = 15;
    public static final int BOOKING_DAYS = 7;

    public enum CheckInState { TOO_EARLY, OPEN, ENDED }

    private TimeRules() {
    }

    private static LocalDateTime at(LocalDate d, int hour) {
        return d.atTime(hour, 0);
    }

    /** Khung giờ coi như đã qua kể từ phút bắt đầu. */
    public static boolean isSlotPast(LocalDate d, int hour, LocalDateTime now) {
        return !now.isBefore(at(d, hour));
    }

    /** Còn đặt được: khung chưa bắt đầu và ngày nằm trong 7 ngày tính từ hôm nay. */
    public static boolean isBookable(LocalDate d, int startHour, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        if (d.isBefore(today) || !d.isBefore(today.plusDays(BOOKING_DAYS))) return false;
        return !isSlotPast(d, startHour, now);
    }

    /** Chỉ được huỷ khi còn hơn 2 giờ trước giờ bắt đầu. */
    public static boolean canCancel(LocalDate d, int startHour, LocalDateTime now) {
        return now.isBefore(at(d, startHour).minusHours(CANCEL_MIN_HOURS));
    }

    public static LocalDateTime checkInOpensAt(LocalDate d, int startHour) {
        return at(d, startHour).minusMinutes(CHECKIN_EARLY_MINUTES);
    }

    public static CheckInState checkInState(LocalDate d, int startHour, int endHour, LocalDateTime now) {
        if (now.isBefore(checkInOpensAt(d, startHour))) {
            return CheckInState.TOO_EARLY;
        }
        return hasEnded(d, endHour, now) ? CheckInState.ENDED : CheckInState.OPEN;
    }

    public static boolean hasEnded(LocalDate d, int endHour, LocalDateTime now) {
        return !now.isBefore(at(d, endHour));
    }

    /** Các giờ (không trùng, thứ tự bất kỳ) có liền nhau không. Danh sách rỗng → false. */
    public static boolean isContiguous(List<Integer> hours) {
        if (hours == null || hours.isEmpty()) {
            return false;
        }
        List<Integer> sorted = new ArrayList<>(hours);
        Collections.sort(sorted);
        for (int i = 1; i < sorted.size(); i++) {
            if (sorted.get(i) != sorted.get(i - 1) + 1) {
                return false;
            }
        }
        return true;
    }

    public static boolean overlaps(int s1, int e1, int s2, int e2) {
        return s1 < e2 && s2 < e1;
    }
}
