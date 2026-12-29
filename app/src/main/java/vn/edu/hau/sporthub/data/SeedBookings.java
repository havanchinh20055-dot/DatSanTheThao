package vn.edu.hau.sporthub.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.TextNormalizer;
import vn.edu.hau.sporthub.util.TimeUtils;

/**
 * Kế hoạch "lịch sử đặt mẫu" (nút debug ở Tài khoản người chơi, spec mục 9): các lượt của chính người chơi
 * trong 13 ngày trước hôm nay, để phần thống kê và tab "Đã qua" có dữ liệu ngay khi demo.
 * Lớp thuần Java: chỉ tính ra danh sách, việc ghi do BookingRepository làm.
 */
public final class SeedBookings {
    /** Kết cục của lượt mẫu: phần lớn đã check-in, một ít không đến, vài lượt đã hủy. */
    public enum Outcome { CHECKED_IN, NO_SHOW, CANCELLED }

    public static final class Item {
        public final Court court;
        public final LocalDate date;
        public final int start;
        public final int end;
        public final Outcome outcome;

        Item(Court court, LocalDate date, int start, int end, Outcome outcome) {
            this.court = court;
            this.date = date;
            this.start = start;
            this.end = end;
            this.outcome = outcome;
        }
    }

    static final int DAYS = 13;
    static final int PER_DAY = 2;
    /** Số phút của mỗi lượt mẫu: 1 hoặc 2 khung giờ. */
    private static final int[] DURATIONS = {60, 120, 60};

    private SeedBookings() {
    }

    public static List<Item> plan(List<Court> courts, LocalDate today) {
        List<Item> out = new ArrayList<>();
        if (courts.isEmpty()) {
            return out;
        }
        List<Court> sorted = new ArrayList<>(courts);
        Collections.sort(sorted, Comparator.comparing(c -> TextNormalizer.normalize(c.name)));
        int i = 0;
        for (int k = 0; k < DAYS; k++) {
            LocalDate date = today.minusDays(DAYS - k);
            for (int j = 0; j < PER_DAY; j++, i++) {
                Court c = sorted.get(i % sorted.size());
                int dur = Math.min(DURATIONS[i % DURATIONS.length], c.closeMinute - c.openMinute);
                // Lượt chẵn buổi tối (18:00), lượt lẻ buổi sáng (09:00), kẹp vào giờ mở cửa của sân.
                int start = Math.max(j == 0 ? 1080 : 540, c.openMinute);
                start = Math.min(start, c.closeMinute - dur);
                Item it = new Item(c, date, start, start + dur, outcomeFor(i));
                if (!overlapsSameCourt(out, it)) {
                    out.add(it);
                }
            }
        }
        return out;
    }

    private static Outcome outcomeFor(int i) {
        int r = i % 10;
        if (r <= 6) {
            return Outcome.CHECKED_IN;
        }
        return r <= 8 ? Outcome.NO_SHOW : Outcome.CANCELLED;
    }

    private static boolean overlapsSameCourt(List<Item> done, Item it) {
        for (Item o : done) {
            if (o.court == it.court && o.date.equals(it.date) && TimeUtils.isOverlap(o.start, o.end, it.start, it.end)) {
                return true;
            }
        }
        return false;
    }

    /** Id cố định cho mỗi lượt mẫu: bấm nút lần nữa thì transaction thấy lượt đã có và bỏ qua. */
    public static String bookingId(String userId, Item it) {
        return "seed_" + userId + "_" + BookingRules.slotId(it.court.id, DateText.iso(it.date), it.start);
    }
}
