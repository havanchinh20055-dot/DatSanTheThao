package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

/**
 * Loại sự kiện ở collection activities ("Hoạt động gần đây" của Admin). Câu hiển thị ghép từ strings.xml
 * theo loại, còn trường message chỉ giữ phần tên, nên đổi ngôn ngữ vẫn đúng.
 */
public enum ActivityType {
    PLAYER_REGISTERED,
    OWNER_SUBMITTED,
    OWNER_RESUBMITTED,
    OWNER_APPROVED,
    OWNER_REJECTED,
    OWNER_REVOKED,
    USER_LOCKED,
    USER_UNLOCKED,
    COURT_HIDDEN,
    COURT_SHOWN,
    COURT_CREATED,
    BOOKING_CREATED;

    @Nullable
    public static ActivityType fromKey(@Nullable String key) {
        for (ActivityType t : values()) {
            if (t.name().equals(key)) {
                return t;
            }
        }
        return null;
    }
}
