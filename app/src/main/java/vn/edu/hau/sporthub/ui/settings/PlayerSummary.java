package vn.edu.hau.sporthub.ui.settings;

import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Booking;

/**
 * Ba con số ở thẻ hồ sơ của người chơi (tab Tài khoản): số lượt sắp tới, số lượt đã check-in và tổng số giờ
 * đã chơi (chỉ tính lượt đã check-in). Lớp thuần Java, có unit test.
 */
public final class PlayerSummary {
    public final int upcoming;
    public final int checkedIn;
    /** Tổng số phút của các lượt đã check-in. */
    public final int playedMinutes;

    private PlayerSummary(int upcoming, int checkedIn, int playedMinutes) {
        this.upcoming = upcoming;
        this.checkedIn = checkedIn;
        this.playedMinutes = playedMinutes;
    }

    public static PlayerSummary of(List<Booking> bookings, LocalDateTime now) {
        int upcoming = 0;
        int checkedIn = 0;
        int minutes = 0;
        for (Booking b : bookings) {
            if (b.date == null) {
                continue;
            }
            Booking.Display d = b.display(now);
            if (d == Booking.Display.UPCOMING) {
                upcoming++;
            } else if (d == Booking.Display.CHECKED_IN) {
                checkedIn++;
                minutes += Math.max(0, b.endMinute - b.startMinute);
            }
        }
        return new PlayerSummary(upcoming, checkedIn, minutes);
    }

    /** Số giờ để hiện: 90 phút → "1,5"; tròn giờ thì không có phần lẻ ("12"). */
    public String hoursText(char decimalSeparator) {
        int whole = playedMinutes / 60;
        int rest = playedMinutes % 60;
        if (rest == 0) {
            return String.valueOf(whole);
        }
        int tenth = Math.round(rest / 6f); // phút → phần mười giờ
        if (tenth == 10) {
            return String.valueOf(whole + 1);
        }
        return whole + String.valueOf(decimalSeparator) + tenth;
    }
}
