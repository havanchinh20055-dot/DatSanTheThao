package vn.edu.hau.sporthub.data.repository;

/** Sân không tồn tại, đã bị xóa mềm, hoặc khoảng giờ nằm ngoài giờ mở cửa hiện tại. */
public class CourtUnavailableException extends RuntimeException {
    public CourtUnavailableException() {
        super("CourtUnavailableException");
    }
}
