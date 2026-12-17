package vn.edu.hau.sporthub.notify;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.util.BookingRules;

/**
 * Lượt nào cần hẹn nhắc giờ, lượt nào cần hủy nhắc (spec mục 7): nhắc lúc giờ bắt đầu − 30 phút, chỉ cho lượt
 * BOOKED mà giờ nhắc chưa qua. Lớp thuần Java, có unit test.
 */
public final class ReminderPlan {
    public static final int REMIND_BEFORE_MINUTES = 30;

    /** Lượt cần hẹn (giờ nhắc còn ở tương lai). */
    public final List<Booking> schedule;
    /** Id các lượt cần hủy nhắc (nếu có): hủy, đã check-in, hoặc đã bắt đầu. Bỏ qua lịch sử cũ. */
    public final List<String> cancel;

    private ReminderPlan(List<Booking> schedule, List<String> cancel) {
        this.schedule = schedule;
        this.cancel = cancel;
    }

    public static LocalDateTime remindAt(Booking b) {
        return BookingRules.at(b.localDate(), b.startMinute).minusMinutes(REMIND_BEFORE_MINUTES);
    }

    /**
     * Lịch nhắc chỉ được hiện cho đúng người đã đặt: đã đăng xuất hoặc người khác đăng nhập trên cùng máy thì
     * bỏ qua, để không lộ lịch của người trước.
     */
    public static boolean belongsTo(String currentUid, String reminderUid) {
        return currentUid != null && currentUid.equals(reminderUid);
    }

    public static ReminderPlan plan(List<Booking> mine, LocalDateTime now) {
        LocalDate yesterday = now.toLocalDate().minusDays(1);
        List<Booking> schedule = new ArrayList<>();
        List<String> cancel = new ArrayList<>();
        for (Booking b : mine) {
            if (b.date == null || b.localDate().isBefore(yesterday)) {
                continue; // lịch sử cũ: nhắc (nếu từng có) đã chạy xong từ lâu
            }
            boolean booked = BookingStatus.BOOKED.name().equals(b.status);
            if (booked && remindAt(b).isAfter(now)) {
                schedule.add(b);
            } else if (!booked || !now.isBefore(BookingRules.at(b.localDate(), b.startMinute))) {
                // Hủy / đã check-in / đã bắt đầu thì hủy nhắc. Lượt BOOKED đã qua giờ nhắc mà chưa bắt đầu thì
                // để yên: lời nhắc có thể đang bị máy trì hoãn (Doze) và vẫn nên hiện.
                cancel.add(b.id);
            }
        }
        return new ReminderPlan(schedule, cancel);
    }
}
