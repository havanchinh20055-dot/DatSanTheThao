package vn.edu.hau.sporthub.data.model;

/**
 * "Khóa" của một khung giờ 1 tiếng, lưu ở slots/{courtId}_{date}_{minute}. Tài liệu tồn tại nghĩa là ô đã có
 * người giữ; id cố định theo sân, ngày, phút nên hai người không thể cùng tạo một ô (Kế hoạch 7.2).
 */
public class Slot {
    public String courtId;
    public String date;
    public int minute;
    public String bookingId;

    public Slot() {
    }

    public Slot(String courtId, String date, int minute, String bookingId) {
        this.courtId = courtId;
        this.date = date;
        this.minute = minute;
        this.bookingId = bookingId;
    }
}
