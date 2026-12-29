package vn.edu.hau.sporthub.ui.scan;

import androidx.annotation.Nullable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.CheckInCode;

/**
 * Chọn lượt để check-in khi người chơi quét mã QR của một sân hoặc nhập mã check-in của một lượt, hoặc lý do
 * không check-in được (Kế hoạch 7.3). Lớp thuần Java, có unit test.
 */
public final class CheckInResolver {
    /**
     * INVALID: mã QR không phải của sân SportHub. WRONG_CODE: mã check-in không khớp lượt nào của mình.
     * CANCELLED / ENDED: lượt của mã check-in đã hủy / đã hết giờ chơi.
     */
    public enum Kind { INVALID, SUCCESS, ALREADY, TOO_EARLY, WRONG_COURT, NONE, WRONG_CODE, CANCELLED, ENDED }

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
        // "Đang check-in được" và "đã check-in" chỉ xét lượt hôm nay và ngày mai (lượt sát nửa đêm mở check-in
        // từ tối hôm trước). "Chưa đến giờ" thì xét lượt sắp tới gần nhất ở sân này vào bất kỳ ngày nào:
        // đến nhầm ngày vẫn quét được và được báo giờ hệ thống mở check-in, thay vì "không có lượt nào".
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
            boolean here = courtId.equals(b.courtId);
            if (here && BookingStatus.BOOKED.name().equals(b.status) && now.isBefore(BookingRules.checkInOpensAt(b))) {
                early = earliest(early, b);
                continue;
            }
            if (!today.equals(d) && !tomorrow.equals(d)) {
                continue;
            }
            if (here && BookingStatus.CHECKED_IN.name().equals(b.status) && inWindow(b, now)) {
                already = earliest(already, b);
            } else if (BookingRules.canCheckIn(b, now)) {
                if (here) {
                    valid = earliest(valid, b);
                } else {
                    elsewhere = earliest(elsewhere, b);
                }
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

    /**
     * Check-in bằng mã (khi không quét được QR): tìm đúng lượt có mã này trong các lượt của chính mình,
     * rồi xét như quét QR nhưng chỉ cho đúng lượt đó. Mã được chuẩn hóa trước (CheckInCode.normalize).
     */
    public static Result resolveByCode(@Nullable String code, List<Booking> mine, LocalDateTime now) {
        String c = CheckInCode.normalize(code);
        Booking b = null;
        if (c != null) {
            for (Booking x : mine) {
                if (x.id != null && x.date != null && c.equals(CheckInCode.of(x.id))) {
                    b = x;
                    break;
                }
            }
        }
        if (b == null) {
            return new Result(Kind.WRONG_CODE, null, null);
        }
        if (BookingStatus.CHECKED_IN.name().equals(b.status)) {
            return new Result(Kind.ALREADY, b, null);
        }
        if (BookingStatus.CANCELLED.name().equals(b.status)) {
            return new Result(Kind.CANCELLED, b, null);
        }
        if (BookingRules.canCheckIn(b, now)) {
            return new Result(Kind.SUCCESS, b, null);
        }
        if (BookingRules.hasEnded(b, now)) {
            return new Result(Kind.ENDED, b, null);
        }
        return new Result(Kind.TOO_EARLY, b, BookingRules.checkInOpensAt(b));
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
