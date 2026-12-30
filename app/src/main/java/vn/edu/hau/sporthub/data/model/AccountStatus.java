package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

/** Trạng thái tài khoản, lưu ở users/{uid}.accountStatus bằng tên enum. */
public enum AccountStatus {
    ACTIVE, LOCKED;

    /** Hồ sơ tạo trước khi có Admin không có trường này: coi như ACTIVE (luật bảo mật cũng hiểu như vậy). */
    public static AccountStatus fromKey(@Nullable String key) {
        return LOCKED.name().equals(key) ? LOCKED : ACTIVE;
    }
}
