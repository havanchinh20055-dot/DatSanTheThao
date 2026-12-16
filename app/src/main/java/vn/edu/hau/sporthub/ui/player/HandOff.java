package vn.edu.hau.sporthub.ui.player;

/**
 * Khoảng giờ người chơi vừa đưa sang màn xác nhận. Khi chính họ đặt thành công, các ô đó thành "đã đặt" và
 * lựa chọn trên lưới bị bỏ: đó không phải "người khác vừa đặt", nên không báo. Quay lại mà không đặt,
 * chọn lại ô hay đổi ngày thì quên khoảng này, để người khác đặt mất thì vẫn được báo.
 */
final class HandOff {
    private int start = -1;
    private int end = -1;

    void remember(int s, int e) {
        start = s;
        end = e;
    }

    /** Màn chi tiết hiện lại; booked = vừa đặt thành công ở màn xác nhận. */
    void returned(boolean booked) {
        if (!booked) {
            clear();
        }
    }

    boolean isMine(int s, int e) {
        return start >= 0 && s == start && e == end;
    }

    void clear() {
        start = -1;
        end = -1;
    }
}
