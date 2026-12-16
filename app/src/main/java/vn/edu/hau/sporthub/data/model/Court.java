package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

/** Sân, lưu ở courts/{courtId}. Đúng các trường của Kế hoạch mục 6.1. */
public class Court {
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
    /** false = sân đã bị xóa (xóa mềm), người chơi không thấy nữa. */
    public boolean active = true;

    public Court() {
    }

    @Exclude
    @Nullable
    public Sport sportEnum() {
        return Sport.fromKey(sport);
    }
}
