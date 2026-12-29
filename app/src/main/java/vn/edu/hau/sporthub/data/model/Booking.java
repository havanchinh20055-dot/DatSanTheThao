package vn.edu.hau.sporthub.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.DateText;

/** Một lượt đặt sân, lưu ở bookings/{bookingId}. Đúng các trường của Kế hoạch mục 6.1. */
public class Booking {
    /** Cách hiển thị một lượt: suy ra từ status và thời gian, không lưu. */
    public enum Display { UPCOMING, CHECKED_IN, CANCELLED, NO_SHOW }

    @DocumentId
    public String id;
    public String courtId;
    /** Lưu kèm tên sân để danh sách hiện nhanh, không phải đọc thêm courts. */
    public String courtName;
    /** Chủ sân, để chủ sân truy vấn lịch đặt của mình. */
    public String ownerId;
    public String userId;
    public String userName;
    /** "yyyy-MM-dd" theo giờ máy (Việt Nam). */
    public String date;
    /** Khoảng [startMinute, endMinute) tính bằng phút trong ngày, tròn giờ (bội số của 60). */
    public int startMinute;
    public int endMinute;
    public long totalPrice;
    /** Tên của {@link BookingStatus}. */
    public String status;
    /** null khi ghi: Firestore tự điền giờ máy chủ. */
    @ServerTimestamp
    public Date createdAt;
    /** null nếu chưa check-in. */
    public Date checkedInAt;

    public Booking() {
    }

    @Exclude
    public LocalDate localDate() {
        return DateText.parseIso(date);
    }

    /** BOOKED mà đã hết giờ chơi thì hiện là "Không đến" (CSDL vẫn giữ BOOKED). */
    @Exclude
    public Display display(LocalDateTime now) {
        if (BookingStatus.CHECKED_IN.name().equals(status)) {
            return Display.CHECKED_IN;
        }
        if (BookingStatus.CANCELLED.name().equals(status)) {
            return Display.CANCELLED;
        }
        return BookingRules.hasEnded(this, now) ? Display.NO_SHOW : Display.UPCOMING;
    }
}
