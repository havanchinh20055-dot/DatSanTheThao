package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Hồ sơ người dùng, lưu ở users/{uid}. Firestore tự đổi qua lại giữa tài liệu và lớp này,
 * nên cần constructor rỗng và các trường public.
 */
public class User {
    public String fullName;
    public String email;
    public String phone;
    /** "player" hoặc "owner" (xem {@link Role}). */
    public String role;
    /**
     * Để null khi ghi: Firestore điền bằng giờ máy chủ, không phụ thuộc giờ trên điện thoại
     * (giờ máy có thể bị chỉnh sai).
     */
    @ServerTimestamp
    public Date createdAt;

    public User() {
    }

    public User(String fullName, String email, String phone, Role role) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role.key();
    }

    /** Không lưu lên Firestore, chỉ để code dùng enum thay cho chuỗi. */
    @Exclude
    @Nullable
    public Role roleEnum() {
        return Role.fromKey(role);
    }
}
