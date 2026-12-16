package vn.edu.hau.sporthub.data.repository;

/** Có ít nhất một ô trong khoảng giờ đã được người khác giữ (phát hiện trong transaction). */
public class SlotTakenException extends RuntimeException {
    public SlotTakenException() {
        super("SlotTakenException");
    }

    /** Firestore có thể bọc lỗi ném ra trong transaction: tìm trong cả chuỗi nguyên nhân. */
    public static boolean isIn(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SlotTakenException) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }
}
