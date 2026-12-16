package vn.edu.hau.datsan.data.repo;

import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.util.QrPayload;

/** Sân. */
public interface CourtRepository {
    /** Sân đang mở và chưa xoá. */
    List<Court> listForPlayer();

    /** Sân chưa xoá của một chủ sân (cả sân tạm đóng). */
    List<Court> listByOwner(long ownerId);

    /** Tìm theo id, kể cả sân đã xoá (để hiển thị vé cũ). */
    Court findById(long id);

    /** @return null nếu mã không khớp sân nào hoặc sân đã xoá. */
    Court findByQr(QrPayload p);

    /** Thêm sân, tự sinh qrToken; trả về id mới. */
    long insert(Court c);

    void update(Court c);

    void setOpen(long id, boolean open);

    /** Xoá mềm; false nếu sân còn lượt "Đã đặt" chưa kết thúc. */
    boolean softDelete(long id, LocalDateTime now);
}
