package vn.edu.hau.sporthub.data.repository;

/** Lượt đặt không còn ở trạng thái BOOKED nên không hủy được. */
public class BookingNotCancellableException extends RuntimeException {
    public BookingNotCancellableException() {
        super("BookingNotCancellableException");
    }
}
