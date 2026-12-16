package vn.edu.hau.datsan.ui.player;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.BookingStatus;

/** Chia lượt đặt của người chơi vào 3 tab: Sắp tới / Đã qua / Đã hủy. */
public final class BookingTabs {
    public final List<BookingDetails> upcoming = new ArrayList<>();
    public final List<BookingDetails> past = new ArrayList<>();
    public final List<BookingDetails> cancelled = new ArrayList<>();

    private BookingTabs() {
    }

    private static final Comparator<BookingDetails> OLDEST_FIRST = (a, b) -> {
        Booking x = a.booking;
        Booking y = b.booking;
        int c = x.date.compareTo(y.date);
        return c != 0 ? c : Integer.compare(x.startHour, y.startHour);
    };

    /**
     * Sắp tới = "Đã đặt" chưa kết thúc, gần nhất trước. Đã qua = đã check-in hoặc vắng mặt,
     * mới nhất trước. Đã hủy = mới nhất trước.
     */
    public static BookingTabs split(List<BookingDetails> all, LocalDateTime now) {
        BookingTabs t = new BookingTabs();
        for (BookingDetails d : all) {
            Booking b = d.booking;
            if (b.status == BookingStatus.CANCELLED) t.cancelled.add(d);
            else if (b.isUpcoming(now)) t.upcoming.add(d);
            else t.past.add(d);
        }
        Collections.sort(t.upcoming, OLDEST_FIRST);
        Collections.sort(t.past, Collections.reverseOrder(OLDEST_FIRST));
        Collections.sort(t.cancelled, Collections.reverseOrder(OLDEST_FIRST));
        return t;
    }
}
