package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Hồ sơ người dùng, lưu ở users/{uid}. Firestore tự đổi qua lại giữa tài liệu và lớp này,
 * nên cần constructor rỗng và các trường public. Khi tạo mới, UserRepository ghi bằng Map (chỉ các trường
 * cần có), không ghi thẳng đối tượng này, để không sinh ra các trường null mà luật bảo mật không cho.
 */
public class User {
    /** Uid, Firestore tự điền khi đọc (không lưu thành trường). */
    @DocumentId
    public String uid;
    public String fullName;
    public String email;
    public String phone;
    /** "player", "owner" hoặc "admin" (xem {@link Role}). */
    public String role;
    /**
     * Để null khi ghi: Firestore điền bằng giờ máy chủ, không phụ thuộc giờ trên điện thoại
     * (giờ máy có thể bị chỉnh sai).
     */
    @ServerTimestamp
    public Date createdAt;

    /** "ACTIVE" / "LOCKED"; thiếu = ACTIVE (xem {@link AccountStatus}). */
    public String accountStatus;
    /** Chỉ chủ sân: "PENDING" / "APPROVED" / "REJECTED"; thiếu = APPROVED (xem {@link OwnerStatus}). */
    public String ownerStatus;
    /** Chỉ chủ sân: thông tin cụm sân gửi duyệt. */
    public OwnerProfile ownerProfile;
    /** Lý do Admin từ chối hoặc thu hồi duyệt gần nhất. */
    public String rejectReason;
    /** Uid Admin duyệt / từ chối gần nhất, và lúc đó. */
    public String reviewedBy;
    public Date reviewedAt;
    /** Lúc chủ sân gửi (hoặc gửi lại) hồ sơ: "ngày gửi" trên thẻ duyệt. */
    public Date submittedAt;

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

    @Exclude
    public AccountStatus accountStatusEnum() {
        return AccountStatus.fromKey(accountStatus);
    }

    @Exclude
    public boolean isLocked() {
        return accountStatusEnum() == AccountStatus.LOCKED;
    }

    /** Chỉ có nghĩa với chủ sân. */
    @Exclude
    public OwnerStatus ownerStatusEnum() {
        return OwnerStatus.fromKey(ownerStatus);
    }

    /** Ngày gửi hồ sơ; hồ sơ cũ chưa có submittedAt thì lấy ngày tạo tài khoản. */
    @Exclude
    @Nullable
    public Date submittedOrCreated() {
        return submittedAt != null ? submittedAt : createdAt;
    }

    @Exclude
    public String venueName() {
        return ownerProfile == null || ownerProfile.venueName == null ? "" : ownerProfile.venueName;
    }
}
