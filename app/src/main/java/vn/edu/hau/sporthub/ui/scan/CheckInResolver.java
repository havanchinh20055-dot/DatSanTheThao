package vn.edu.hau.sporthub.ui.scan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.util.BookingRules;

/**
 * Chọn lượt để check-in khi người chơi quét mã của một sân, hoặc lý do không check-in được
 * (Kế hoạch 7.3). Lớp thuần Java, có unit test.
 */
public final class CheckInResolver {
    public enum Kind { INVALID, SUCCESS, ALREADY, TOO_EARLY, WRONG_COURT, NONE }

    public static final class Result {
        public final Kind kind;
        /** Lượt liên quan; null với INVALID và NONE. */
        public final Booking booking;
        /** Giờ mở check-in, chỉ có với TOO_EARLY. */
        public final LocalDateTime opensAt;

        Result(Kind kind, Booking booking, LocalDateTime opensAt) {
            this.kind = kind;
            this.booking = booking;
            this.opensAt = opensAt;
        }
    }

    private CheckInResolver() {
    }

    /**
     * Thứ tự: mã sai → đã check-in lượt đang diễn ra ở sân này (quét lại không check-in nhầm lượt kế
     * tiếp) → lượt hợp lệ sớm nhất → lượt chưa tới giờ sớm nhất → lượt hợp lệ ở sân khác → không có.
     */
    public static Result resolve(String courtId, boolean courtExists, List<Booking> mine, LocalDateTime now) {
        if (courtId == null || !courtExists) {
            return new Result(Kind.INVALID, null, null);
        }
        LocalDate today = now.toLocalDate();
        // Lượt 00:00 ngày mai mở check-in từ 23:45 hôm nay, nên xét cả lượt ngày mai cho "đang check-in được"
        // và "đã check-in"; còn "chưa đến giờ" chỉ báo cho lượt hôm nay.
        LocalDate tomorrow = today.plusDays(1);
        Booking already = null;
        Booking valid = null;
        Booking early = null;
        Booking elsewhere = null;
        for (Booking b : mine) {
            if (b.date == null) {
                continue;
            }
            LocalDate d = b.localDate();
            boolean isToday = today.equals(d);
            if (!isToday && !tomorrow.equals(d)) {
                continue;
            }
            boolean here = courtId.equals(b.courtId);
            if (here && BookingStatus.CHECKED_IN.name().equals(b.status) && inWindow(b, now)) {
                already = earliest(already, b);
            } else if (BookingRules.canCheckIn(b, now)) {
                if (here) {
                    valid = earliest(valid, b);
                } else {
                    elsewhere = earliest(elsewhere, b);
                }
            } else if (isToday && here && BookingStatus.BOOKED.name().equals(b.status)
                    && now.isBefore(BookingRules.checkInOpensAt(b))) {
                early = earliest(early, b);
            }
        }
        if (already != null) {
            return new Result(Kind.ALREADY, already, null);
        }
        if (valid != null) {
            return new Result(Kind.SUCCESS, valid, null);
        }
        if (early != null) {
            return new Result(Kind.TOO_EARLY, early, BookingRules.checkInOpensAt(early));
        }
        if (elsewhere != null) {
            return new Result(Kind.WRONG_COURT, elsewhere, null);
        }
        return new Result(Kind.NONE, null, null);
    }

    private static boolean inWindow(Booking b, LocalDateTime now) {
        return !now.isBefore(BookingRules.checkInOpensAt(b)) && !BookingRules.hasEnded(b, now);
    }

    /** So theo ngày + giờ bắt đầu (không chỉ phút): lượt 23:00 hôm nay sớm hơn lượt 00:00 ngày mai. */
    private static Booking earliest(Booking current, Booking b) {
        return current == null || startOf(b).isBefore(startOf(current)) ? b : current;
    }

    private static LocalDateTime startOf(Booking b) {
        return BookingRules.at(b.localDate(), b.startMinute);
    }
}
