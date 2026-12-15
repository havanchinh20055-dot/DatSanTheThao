package vn.edu.hau.datsan.ui.scan;

import java.time.LocalDateTime;

import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.CheckInResult;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.util.QrPayload;

/**
 * Biến chuỗi đọc được từ mã QR thành kết quả check-in (spec §6.3).
 * Không phụ thuộc Android: việc tra sân và check-in được truyền vào.
 */
public final class ScanResolver {
    public enum Kind { INVALID, SUCCESS, ALREADY, TOO_EARLY, NONE }

    public interface CourtFinder {
        /** @return null nếu không có sân (sai mã, sân đã xóa). */
        Court find(QrPayload p);
    }

    public interface CheckInAction {
        CheckInResult checkIn(long courtId);
    }

    public static final class Outcome {
        public final Kind kind;
        public final Court court;
        public final BookingDetails details;
        public final LocalDateTime opensAt;

        Outcome(Kind kind, Court court, BookingDetails details, LocalDateTime opensAt) {
            this.kind = kind;
            this.court = court;
            this.details = details;
            this.opensAt = opensAt;
        }

        /** Hiện nút "Đặt sân này": không có lượt phù hợp và sân đang mở. */
        public boolean canBook() {
            return kind == Kind.NONE && court != null && court.open;
        }
    }

    private ScanResolver() {
    }

    public static Outcome resolve(String raw, CourtFinder finder, CheckInAction action) {
        QrPayload p = QrPayload.parse(raw);
        if (p == null) return new Outcome(Kind.INVALID, null, null, null);
        Court court = finder.find(p);
        if (court == null) return new Outcome(Kind.INVALID, null, null, null);
        CheckInResult r = action.checkIn(court.id);
        Kind kind;
        switch (r.outcome) {
            case SUCCESS: kind = Kind.SUCCESS; break;
            case ALREADY: kind = Kind.ALREADY; break;
            case TOO_EARLY: kind = Kind.TOO_EARLY; break;
            default: kind = Kind.NONE; break;
        }
        return new Outcome(kind, court, r.details, r.opensAt);
    }
}
