package vn.edu.hau.datsan.data.repo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.CheckInResult;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.model.Role;

/** Lượt đặt sân. */
public interface BookingRepository {
    /** PAST: khung đã bắt đầu/đã qua hoặc ngoài 7 ngày cho phép đặt. */
    enum BookStatus { OK, CONFLICT, COURT_CLOSED, PAST }

    /** Các lượt không bị huỷ của một sân trong một ngày, theo giờ. */
    List<Booking> activeForCourtOnDate(long courtId, LocalDate d);

    /** Đặt [startHour, endHour) trong một transaction, kiểm tra trùng lại trước khi lưu. */
    BookStatus book(long userId, Court c, LocalDate d, int startHour, int endHour, LocalDateTime now);

    /** Mọi lượt đặt của người chơi, mới nhất trước. */
    List<BookingDetails> forUser(long userId);

    BookingDetails findDetails(long bookingId);

    /**
     * Huỷ lượt "Đã đặt". Người chơi: chỉ khi còn hơn 2 giờ trước giờ bắt đầu.
     * Chủ sân: chỉ khi lượt chưa bắt đầu.
     */
    boolean cancel(long bookingId, Role by, LocalDateTime now);

    /** Check-in khi người chơi quét QR tại sân. */
    CheckInResult checkIn(long userId, long courtId, LocalDateTime now);

    /** Chủ sân check-in hộ (chỉ trong khung check-in). */
    boolean ownerCheckIn(long bookingId, LocalDateTime now);

    /** Các lượt không bị huỷ của mọi sân thuộc chủ sân trong một ngày. */
    List<BookingDetails> forOwnerOnDate(long ownerId, LocalDate d);

    /** Số khung 1 giờ còn trống và chưa qua trong hôm nay. */
    int freeSlotsToday(long courtId, LocalDateTime now);

    /** Giờ bắt đầu của khung trống gần nhất hôm nay; null nếu hết. */
    Integer nextFreeHourToday(long courtId, LocalDateTime now);
}
