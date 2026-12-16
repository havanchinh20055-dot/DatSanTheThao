package vn.edu.hau.sporthub.ui.owner;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.util.TextNormalizer;

/** Lịch hôm nay của chủ sân: lượt không hủy, gom theo sân (Kế hoạch màn 10). Lớp thuần Java. */
public final class TodaySchedule {
    public static final class Section {
        public final String courtName;
        public final List<Booking> bookings;

        Section(String courtName, List<Booking> bookings) {
            this.courtName = courtName;
            this.bookings = bookings;
        }
    }

    public final List<Section> sections;
    public final int total;
    public final int checkedIn;

    private TodaySchedule(List<Section> sections, int total, int checkedIn) {
        this.sections = sections;
        this.total = total;
        this.checkedIn = checkedIn;
    }

    /** now để dành cho cách hiển thị theo giờ; việc gom nhóm không phụ thuộc vào nó. */
    public static TodaySchedule build(List<Booking> all, LocalDateTime now) {
        // Gom theo id sân (hai sân trùng tên vẫn tách riêng), giữ tên sân của lượt đầu tiên gặp.
        Map<String, List<Booking>> byCourt = new LinkedHashMap<>();
        int total = 0;
        int checkedIn = 0;
        for (Booking b : all) {
            if (BookingStatus.CANCELLED.name().equals(b.status)) {
                continue;
            }
            total++;
            if (BookingStatus.CHECKED_IN.name().equals(b.status)) {
                checkedIn++;
            }
            String key = b.courtId != null ? b.courtId : String.valueOf(b.courtName);
            List<Booking> list = byCourt.get(key);
            if (list == null) {
                list = new ArrayList<>();
                byCourt.put(key, list);
            }
            list.add(b);
        }
        List<Section> sections = new ArrayList<>();
        for (List<Booking> list : byCourt.values()) {
            Collections.sort(list, Comparator.comparingInt(b -> b.startMinute));
            sections.add(new Section(list.get(0).courtName, list));
        }
        Collections.sort(sections, Comparator.comparing(s -> TextNormalizer.normalize(s.courtName)));
        return new TodaySchedule(sections, total, checkedIn);
    }
}
