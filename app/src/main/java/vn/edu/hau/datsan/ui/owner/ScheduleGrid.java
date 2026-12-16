package vn.edu.hau.datsan.ui.owner;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingStatus;

/** Tính lưới "giờ × sân" của lịch đặt chủ sân. Không phụ thuộc Android. */
public final class ScheduleGrid {
    public enum CellStatus { WAITING, ARRIVED, ABSENT }

    /** Một ô trong cột của sân: một lượt đặt (có thể nhiều giờ) hoặc một giờ trống. */
    public static final class Segment {
        public final int start;
        public final int end;
        /** null nếu giờ trống. */
        public final Booking booking;

        Segment(int start, int end, Booking booking) {
            this.start = start;
            this.end = end;
            this.booking = booking;
        }
    }

    private ScheduleGrid() {
    }

    /** Cột của một sân trong [open, close): lượt đặt gộp thành một ô, mỗi giờ trống là một ô. */
    public static List<Segment> column(List<Booking> bookings, int open, int close) {
        List<Booking> sorted = new ArrayList<>(bookings);
        Collections.sort(sorted, (a, b) -> Integer.compare(a.startHour, b.startHour));
        List<Segment> out = new ArrayList<>();
        int h = open;
        for (Booking b : sorted) {
            int s = Math.max(b.startHour, h);
            int e = Math.min(b.endHour, close);
            if (e <= s) continue;
            for (; h < s; h++) out.add(new Segment(h, h + 1, null));
            out.add(new Segment(s, e, b));
            h = e;
        }
        for (; h < close; h++) out.add(new Segment(h, h + 1, null));
        return out;
    }

    public static CellStatus status(Booking b, LocalDateTime now) {
        if (b.status == BookingStatus.CHECKED_IN) return CellStatus.ARRIVED;
        return b.isAbsent(now) ? CellStatus.ABSENT : CellStatus.WAITING;
    }

    /** Tên gọi (chữ cuối của họ tên) để ô lịch ngắn gọn: "Hà Văn Chính" → "Chính". */
    public static String givenName(String fullName) {
        if (fullName == null) return "";
        String t = fullName.trim();
        int i = t.lastIndexOf(' ');
        return i < 0 ? t : t.substring(i + 1);
    }

    /** Tách "Khu · Sân 1" thành {"Khu", "Sân 1"} theo dấu " · " cuối; không có dấu thì {null, tên}. */
    public static String[] splitCourtName(String name) {
        int i = name.lastIndexOf(" · ");
        if (i < 0) return new String[]{null, name};
        return new String[]{name.substring(0, i), name.substring(i + 3)};
    }
}
