package vn.edu.hau.datsan.data.model;

/** Lượt đặt kèm thông tin sân và người đặt, để hiển thị. */
public class BookingDetails {
    public final Booking booking;
    public final Court court;
    public final User user;

    public BookingDetails(Booking booking, Court court, User user) {
        this.booking = booking;
        this.court = court;
        this.user = user;
    }
}
