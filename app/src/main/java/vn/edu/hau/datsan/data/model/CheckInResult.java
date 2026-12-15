package vn.edu.hau.datsan.data.model;

import java.time.LocalDateTime;

/** Kết quả quét QR check-in. */
public class CheckInResult {
    public enum Outcome { SUCCESS, ALREADY, TOO_EARLY, NONE }

    public final Outcome outcome;
    /** Lượt đặt liên quan (null khi NONE). */
    public final BookingDetails details;
    /** Thời điểm bắt đầu được check-in (chỉ có khi TOO_EARLY). */
    public final LocalDateTime opensAt;

    public CheckInResult(Outcome outcome, BookingDetails details, LocalDateTime opensAt) {
        this.outcome = outcome;
        this.details = details;
        this.opensAt = opensAt;
    }
}
