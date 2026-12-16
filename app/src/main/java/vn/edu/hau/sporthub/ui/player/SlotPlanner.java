package vn.edu.hau.sporthub.ui.player;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import vn.edu.hau.sporthub.util.BookingRules;

/**
 * Trạng thái lưới ô 30 phút của một sân trong một ngày và quy tắc chọn ô (chỉ chọn ô trống, liền nhau).
 * Lớp thuần Java để kiểm thử; ViewModel gọi load() mỗi khi sân, ngày hoặc các ô đã giữ thay đổi.
 */
public class SlotPlanner {
    public enum State { FREE, TAKEN, PAST, SELECTED }

    public enum Pick { SELECTED, DESELECTED, NOT_CONTIGUOUS, UNAVAILABLE }

    private final TreeSet<Integer> selected = new TreeSet<>();
    private final Map<Integer, State> base = new HashMap<>();
    private final List<Integer> minutes = new ArrayList<>();
    private LocalDate date;

    /**
     * Tính lại trạng thái các ô. Đổi ngày thì bỏ chọn (không cần báo). Cùng ngày mà có ô đang chọn
     * vừa bị giữ, đã qua giờ hoặc nằm ngoài giờ mở cửa mới thì bỏ chọn hết.
     *
     * @return true nếu lựa chọn cũ bị bỏ vì ô không còn trống (để báo cho người dùng).
     */
    public boolean load(LocalDate d, int open, int close, Set<Integer> taken, LocalDateTime now) {
        boolean sameDay = d.equals(date);
        date = d;
        minutes.clear();
        base.clear();
        for (int m : BookingRules.slotMinutes(open, close)) {
            minutes.add(m);
            State s;
            if (BookingRules.isPast(d, m, now)) {
                s = State.PAST; // đã qua thì luôn xám, kể cả ô đã có người đặt
            } else if (taken.contains(m)) {
                s = State.TAKEN;
            } else {
                s = State.FREE;
            }
            base.put(m, s);
        }
        if (!sameDay) {
            selected.clear();
            return false;
        }
        for (int m : selected) {
            if (base.get(m) != State.FREE) {
                selected.clear();
                return true;
            }
        }
        return false;
    }

    public List<Integer> minutes() {
        return Collections.unmodifiableList(minutes);
    }

    public State state(int minute) {
        if (selected.contains(minute)) {
            return State.SELECTED;
        }
        State s = base.get(minute);
        return s == null ? State.PAST : s;
    }

    public Pick toggle(int minute) {
        if (selected.contains(minute)) {
            if (minute == selected.first() || minute == selected.last()) {
                selected.remove(minute);
            } else {
                // Bấm ô ở giữa: giữ các ô phía trước nó, bỏ từ nó trở về sau.
                selected.tailSet(minute, true).clear();
            }
            return Pick.DESELECTED;
        }
        if (base.get(minute) != State.FREE) {
            return Pick.UNAVAILABLE;
        }
        int step = BookingRules.SLOT_MINUTES;
        if (!selected.isEmpty() && minute != selected.first() - step && minute != selected.last() + step) {
            return Pick.NOT_CONTIGUOUS;
        }
        selected.add(minute);
        return Pick.SELECTED;
    }

    /** Phút bắt đầu, −1 nếu chưa chọn. */
    public int start() {
        return selected.isEmpty() ? -1 : selected.first();
    }

    /** Phút kết thúc (không tính), −1 nếu chưa chọn. */
    public int end() {
        return selected.isEmpty() ? -1 : selected.last() + BookingRules.SLOT_MINUTES;
    }

    public int selectedMinutes() {
        return selected.size() * BookingRules.SLOT_MINUTES;
    }

    /** Đủ tối thiểu 60 phút (2 ô) để sang màn xác nhận. */
    public boolean canContinue() {
        return selectedMinutes() >= BookingRules.MIN_BOOKING_MINUTES;
    }

    public void clear() {
        selected.clear();
    }
}
