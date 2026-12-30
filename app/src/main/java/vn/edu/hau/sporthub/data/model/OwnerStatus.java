package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

/** Trạng thái duyệt hồ sơ chủ sân, lưu ở users/{uid}.ownerStatus bằng tên enum. */
public enum OwnerStatus {
    PENDING, APPROVED, REJECTED;

    /**
     * Chủ sân tạo trước khi có Admin không có trường này: coi như đã duyệt, để 8 chủ sân demo vẫn dùng được
     * mà không phải sửa dữ liệu (luật bảo mật cũng hiểu như vậy).
     */
    public static OwnerStatus fromKey(@Nullable String key) {
        if (PENDING.name().equals(key)) {
            return PENDING;
        }
        return REJECTED.name().equals(key) ? REJECTED : APPROVED;
    }
}
