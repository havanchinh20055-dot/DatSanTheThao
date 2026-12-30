package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

/** Sân, lưu ở courts/{courtId}. Các trường của Kế hoạch mục 6.1, thêm hiddenBy cho vai trò Admin. */
public class Court {
    /** Giá trị của {@link #hiddenBy}. */
    public static final String HIDDEN_BY_ADMIN = "admin";
    public static final String HIDDEN_BY_SYSTEM = "system";

    /** Trạng thái hiển thị, suy ra từ cặp active + hiddenBy (không lưu). */
    public enum Visibility {
        /** active = true: người chơi thấy và đặt được. */
        VISIBLE,
        /** Admin ẩn bằng tay; chỉ Admin hiện lại được. */
        HIDDEN_BY_ADMIN,
        /** Ẩn tự động vì chủ sân bị khoá / bị từ chối; tự hiện lại khi chủ sân hoạt động và đã duyệt. */
        HIDDEN_BY_SYSTEM,
        /** active = false, hiddenBy = null: chủ sân đã xóa (xóa mềm), không hiện ở đâu nữa. */
        DELETED
    }

    /** Id tài liệu, Firestore tự điền khi đọc (không lưu thành trường). */
    @DocumentId
    public String id;
    public String name;
    /** Key của {@link Sport}, ví dụ "football". */
    public String sport;
    public String address;
    /** Giá mỗi giờ, VNĐ. */
    public long pricePerHour;
    /** Giờ mở/đóng cửa tính bằng phút trong ngày, ví dụ 360 = 06:00. */
    public int openMinute;
    public int closeMinute;
    /** Có thể rỗng: khi đó app hiện bìa minh họa theo môn. */
    public String imageUrl = "";
    public String ownerId;
    /** true = người chơi thấy và đặt được. false = đã ẩn hoặc đã xóa (xem {@link #hiddenBy}). */
    public boolean active = true;
    /** Khi active = false: "admin", "system", hoặc null nếu chủ sân đã xóa sân. */
    @Nullable
    public String hiddenBy;

    public Court() {
    }

    @Exclude
    @Nullable
    public Sport sportEnum() {
        return Sport.fromKey(sport);
    }

    @Exclude
    public Visibility visibility() {
        if (active) {
            return Visibility.VISIBLE;
        }
        if (HIDDEN_BY_ADMIN.equals(hiddenBy)) {
            return Visibility.HIDDEN_BY_ADMIN;
        }
        return HIDDEN_BY_SYSTEM.equals(hiddenBy) ? Visibility.HIDDEN_BY_SYSTEM : Visibility.DELETED;
    }
}
