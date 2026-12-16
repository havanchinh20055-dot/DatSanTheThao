package vn.edu.hau.sporthub.ui.player;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Booking;

/** Chia lượt đặt của người chơi vào hai tab của "Lịch của tôi" (spec mục 7). */
public final class BookingTabs {
    /** Lượt BOOKED chưa kết thúc, gần nhất trước. */
    public final List<Booking> upcoming = new ArrayList<>();
    /** Còn lại (đã check-in, đã hủy, không đến), mới nhất trước. */
    public final List<Booking> past = new ArrayList<>();

    private static final Comparator<Booking> OLDEST_FIRST = (a, b) -> {
        int c = a.date.compareTo(b.date); // "yyyy-MM-dd" so theo chữ cũng đúng thứ tự ngày
        return c != 0 ? c : Integer.compare(a.startMinute, b.startMinute);
    };

    private BookingTabs() {
    }

    public static BookingTabs split(List<Booking> all, LocalDateTime now) {
        BookingTabs t = new BookingTabs();
        for (Booking b : all) {
            if (b.display(now) == Booking.Display.UPCOMING) {
                t.upcoming.add(b);
            } else {
                t.past.add(b);
            }
        }
        Collections.sort(t.upcoming, OLDEST_FIRST);
        Collections.sort(t.past, Collections.reverseOrder(OLDEST_FIRST));
        return t;
    }
}
