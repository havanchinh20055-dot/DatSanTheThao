package vn.edu.hau.datsan.data.model;

/** Trạng thái lưu trong CSDL. "Vắng mặt" không lưu mà suy ra (xem Booking.isAbsent). */
public enum BookingStatus {
    BOOKED, CHECKED_IN, CANCELLED
}
