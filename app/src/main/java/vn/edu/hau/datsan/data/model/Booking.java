package vn.edu.hau.datsan.data.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import vn.edu.hau.datsan.util.TimeRules;

/** Một lượt đặt: một sân, một ngày, một khoảng giờ liền nhau [startHour, endHour). */
public class Booking {
    public long id;
    public long courtId;
    public long userId;
    public LocalDate date;
    public int startHour;
    public int endHour;
    public int totalPrice;
    public BookingStatus status;
    public Role cancelledBy;
    public Long createdAt;
    public Long checkedInAt;
    public Long cancelledAt;

    public int hours() {
        return endHour - startHour;
    }

    /** Vắng mặt: vẫn "Đã đặt" nhưng đã qua giờ kết thúc. */
    public boolean isAbsent(LocalDateTime now) {
        return status == BookingStatus.BOOKED && TimeRules.hasEnded(date, endHour, now);
    }

    /** Sắp tới: "Đã đặt" và chưa kết thúc. */
    public boolean isUpcoming(LocalDateTime now) {
        return status == BookingStatus.BOOKED && !TimeRules.hasEnded(date, endHour, now);
    }
}
