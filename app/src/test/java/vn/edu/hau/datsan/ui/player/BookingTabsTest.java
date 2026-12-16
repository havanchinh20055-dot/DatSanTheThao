package vn.edu.hau.datsan.ui.player;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.BookingStatus;

public class BookingTabsTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);
    private static final LocalDateTime NOW = TODAY.atTime(18, 30);

    private static BookingDetails d(long id, LocalDate date, int start, int end, BookingStatus s) {
        Booking b = new Booking();
        b.id = id;
        b.date = date;
        b.startHour = start;
        b.endHour = end;
        b.status = s;
        return new BookingDetails(b, null, null);
    }

    private static List<Long> ids(List<BookingDetails> list) {
        List<Long> out = new ArrayList<>();
        for (BookingDetails x : list) out.add(x.booking.id);
        return out;
    }

    // Đầu vào theo thứ tự repo trả về: mới nhất trước.
    private final List<BookingDetails> all = Arrays.asList(
            d(1, TODAY.plusDays(3), 19, 20, BookingStatus.BOOKED),
            d(2, TODAY.plusDays(1), 7, 9, BookingStatus.BOOKED),
            d(3, TODAY.plusDays(1), 18, 19, BookingStatus.CANCELLED),
            d(4, TODAY, 18, 20, BookingStatus.BOOKED),        // đang diễn ra → sắp tới
            d(5, TODAY, 16, 17, BookingStatus.BOOKED),        // đã kết thúc → vắng mặt
            d(6, TODAY, 9, 10, BookingStatus.CHECKED_IN),
            d(7, TODAY.minusDays(2), 20, 21, BookingStatus.CANCELLED),
            d(8, TODAY.minusDays(5), 6, 8, BookingStatus.CHECKED_IN));

    @Test
    public void upcomingAreBookedAndNotEndedSoonestFirst() {
        assertEquals(Arrays.asList(4L, 2L, 1L), ids(BookingTabs.split(all, NOW).upcoming));
    }

    @Test
    public void pastAreCheckedInOrAbsentNewestFirst() {
        assertEquals(Arrays.asList(5L, 6L, 8L), ids(BookingTabs.split(all, NOW).past));
    }

    @Test
    public void cancelledNewestFirst() {
        assertEquals(Arrays.asList(3L, 7L), ids(BookingTabs.split(all, NOW).cancelled));
    }

    @Test
    public void bookingEndingExactlyNowIsPast() {
        List<BookingDetails> one = Arrays.asList(d(9, TODAY, 17, 18, BookingStatus.BOOKED));
        BookingTabs t = BookingTabs.split(one, TODAY.atTime(18, 0));
        assertEquals(0, t.upcoming.size());
        assertEquals(Arrays.asList(9L), ids(t.past));
    }
}
