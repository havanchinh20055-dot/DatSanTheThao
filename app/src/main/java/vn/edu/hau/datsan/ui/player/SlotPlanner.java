package vn.edu.hau.datsan.ui.player;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingStatus;
import vn.edu.hau.datsan.util.TimeRules;

/**
 * Trạng thái lưới khung giờ của một sân trong một ngày và quy tắc chọn khung
 * (chỉ chọn được các khung trống, liền nhau). Lớp thuần Java để kiểm thử.
 */
public class SlotPlanner {
    public enum State { FREE, TAKEN, MINE, PAST, SELECTED }

    public enum Pick { SELECTED, DESELECTED, NOT_CONTIGUOUS, UNAVAILABLE }

    private final long userId;
    private final TreeSet<Integer> selected = new TreeSet<>();
    private final State[] base = new State[TimeRules.CLOSE_HOUR];
    private LocalDate date;

    public SlotPlanner(long userId) {
        this.userId = userId;
    }

    /** Giờ bắt đầu của các khung: 06..22. */
    public static List<Integer> hours() {
        List<Integer> h = new ArrayList<>();
        for (int i = TimeRules.OPEN_HOUR; i < TimeRules.CLOSE_HOUR; i++) h.add(i);
        return h;
    }

    /**
     * Nạp lượt đặt của ngày. Đổi ngày thì bỏ chọn. Cùng ngày thì giữ lựa chọn nếu mọi khung
     * vẫn trống, ngược lại bỏ chọn hết.
     *
     * @return true nếu lựa chọn cũ bị bỏ vì có khung không còn trống.
     */
    public boolean load(LocalDate d, List<Booking> bookings, LocalDateTime now) {
        boolean sameDay = d.equals(date);
        date = d;
        for (int h = TimeRules.OPEN_HOUR; h < TimeRules.CLOSE_HOUR; h++) {
            base[h] = TimeRules.isSlotPast(d, h, now) ? State.PAST : State.FREE;
        }
        for (Booking b : bookings) {
            if (b.status == BookingStatus.CANCELLED) continue;
            for (int h = Math.max(b.startHour, TimeRules.OPEN_HOUR);
                 h < Math.min(b.endHour, TimeRules.CLOSE_HOUR); h++) {
                if (base[h] != State.PAST) base[h] = b.userId == userId ? State.MINE : State.TAKEN;
            }
        }
        if (!sameDay) {
            selected.clear();
            return false;
        }
        for (int h : selected) {
            if (base[h] != State.FREE) {
                selected.clear();
                return true;
            }
        }
        return false;
    }

    public State state(int hour) {
        return selected.contains(hour) ? State.SELECTED : base[hour];
    }

    public Pick toggle(int hour) {
        if (selected.contains(hour)) {
            if (hour == selected.first() || hour == selected.last()) {
                selected.remove(hour);
            } else {
                // Bấm khung ở giữa: giữ các khung phía trước nó.
                selected.tailSet(hour, true).clear();
            }
            return Pick.DESELECTED;
        }
        if (base[hour] != State.FREE) return Pick.UNAVAILABLE;
        if (!selected.isEmpty() && hour != selected.first() - 1 && hour != selected.last() + 1) {
            return Pick.NOT_CONTIGUOUS;
        }
        selected.add(hour);
        return Pick.SELECTED;
    }

    public List<Integer> selection() {
        return Collections.unmodifiableList(new ArrayList<>(selected));
    }

    public void clear() {
        selected.clear();
    }

    /** -1 nếu chưa chọn. */
    public int startHour() {
        return selected.isEmpty() ? -1 : selected.first();
    }

    /** Giờ kết thúc (không tính), -1 nếu chưa chọn. */
    public int endHour() {
        return selected.isEmpty() ? -1 : selected.last() + 1;
    }

    public LocalDate date() {
        return date;
    }
}
