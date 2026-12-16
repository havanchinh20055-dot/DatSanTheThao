package vn.edu.hau.sporthub;

import java.time.LocalDate;
import java.time.LocalDateTime;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.util.DateText;

/** Dữ liệu dùng chung cho các test về đặt sân. */
public final class TestBookings {
    /** Thứ Sáu 18/12/2026. */
    public static final LocalDate D = LocalDate.of(2026, 12, 18);
    /** 17:10 ngày D. */
    public static final LocalDateTime NOW = D.atTime(17, 10);

    private TestBookings() {
    }

    public static Booking booking(LocalDate date, int start, int end, String status) {
        Booking b = new Booking();
        b.id = "b" + date + start;
        b.date = DateText.iso(date);
        b.startMinute = start;
        b.endMinute = end;
        b.status = status;
        return b;
    }
}
