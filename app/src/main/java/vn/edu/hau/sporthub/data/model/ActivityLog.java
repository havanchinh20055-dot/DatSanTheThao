package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/** Một sự kiện ở activities/{id}. Chỉ Admin đọc được; ai đăng nhập cũng ghi được sự kiện của chính mình. */
public class ActivityLog {
    @DocumentId
    public String id;
    /** Tên của {@link ActivityType}. */
    public String type;
    /** Phần tên ghép vào câu, ví dụ "Trần Quốc Huy · Mỹ Đình Arena". */
    public String message;
    /** Người tạo sự kiện (người chơi, chủ sân hoặc Admin). */
    public String userId;
    @ServerTimestamp
    public Date createdAt;

    public ActivityLog() {
    }

    @Exclude
    @Nullable
    public ActivityType typeEnum() {
        return ActivityType.fromKey(type);
    }
}
