package vn.edu.hau.sporthub.data.repository;

/** Có ít nhất một ô trong khoảng giờ đã được người khác giữ (phát hiện trong transaction). */
public class SlotTakenException extends RuntimeException {
    public SlotTakenException() {
        super("SlotTakenException");
    }
}
