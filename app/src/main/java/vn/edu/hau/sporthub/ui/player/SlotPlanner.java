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
 * Trạng thái lưới khung giờ (mỗi khung 1 tiếng, tròn giờ) của một sân trong một ngày và quy tắc chọn
 * khung: chỉ chọn khung trống, nhiều khung thì phải liền nhau (07:00 – 08:00 rồi 08:00 – 09:00).
 * Lớp thuần Java để kiểm thử; ViewModel gọi load() mỗi khi sân, ngày hoặc các ô đã giữ thay đổi.
 */
public class SlotPlanner {
    public enum State { FREE, TAKEN, PAST, SELECTED }

    public enum Pick { SELECTED, DESELECTED, NOT_CONTIGUOUS, UNAVAILABLE }

    /** Lý do bỏ lựa chọn khi tính lại: không bỏ; có ô vừa bị người khác giữ; ô đã qua giờ hoặc ngoài giờ mở cửa. */
    public enum Drop { NONE, TAKEN, UNAVAILABLE }

    private final TreeSet<Integer> selected = new TreeSet<>();
    private final Map<Integer, State> base = new HashMap<>();
    private final List<Integer> minutes = new ArrayList<>();
    private LocalDate date;

    /**
     * Tính lại trạng thái các ô. Đổi ngày thì bỏ chọn (không cần báo). Cùng ngày mà có ô đang chọn
     * vừa bị giữ, đã qua giờ hoặc nằm ngoài giờ mở cửa mới thì bỏ chọn hết.
     *
     * @return lý do lựa chọn cũ bị bỏ (để báo đúng cho người dùng); NONE nếu giữ nguyên hoặc đổi ngày.
     */
    public Drop load(LocalDate d, int open, int close, Set<Integer> taken, LocalDateTime now) {
        boolean sameDay = d.equals(date);
        date = d;
        minutes.clear();
        base.clear();
        for (int m : BookingRules.gridMinutes(open, close)) {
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
            return Drop.NONE;
        }
        Drop drop = Drop.NONE;
        for (int m : selected) {
            State s = base.get(m);
            if (s == State.TAKEN) {
                drop = Drop.TAKEN;
                break;
            }
            if (s != State.FREE) {
                drop = Drop.UNAVAILABLE;
            }
        }
        if (drop != Drop.NONE) {
            selected.clear();
        }
        return drop;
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

    /** Chọn ít nhất một khung là sang được màn xác nhận. */
    public boolean canContinue() {
        return selectedMinutes() >= BookingRules.MIN_BOOKING_MINUTES;
    }

    public void clear() {
        selected.clear();
    }
}
