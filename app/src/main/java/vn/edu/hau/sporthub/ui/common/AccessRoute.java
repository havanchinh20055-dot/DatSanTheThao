package vn.edu.hau.sporthub.ui.common;

import androidx.annotation.Nullable;

import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;

/**
 * Điều hướng theo vai trò và trạng thái: từ hồ sơ users/{uid} suy ra phải mở khu nào của app.
 * Lớp thuần Java nên có unit test. Thứ tự ưu tiên: bị khoá → chờ duyệt / bị từ chối (chủ sân) → theo vai trò.
 */
public final class AccessRoute {

    public enum Destination {
        /** Chưa đăng nhập. */
        SIGNED_OUT,
        /** Đã đăng nhập nhưng chưa có hồ sơ (đăng ký dở). */
        NEEDS_PROFILE,
        PLAYER,
        OWNER,
        ADMIN,
        /** Màn "Tài khoản đã bị khoá". */
        LOCKED,
        /** Màn "Hồ sơ đang chờ duyệt". */
        OWNER_PENDING,
        /** Màn "Hồ sơ bị từ chối". */
        OWNER_REJECTED,
        /** Hồ sơ hỏng (vai trò lạ). */
        INVALID
    }

    private AccessRoute() {
    }

    /** user = null: tài liệu hồ sơ không tồn tại. */
    public static Destination of(@Nullable User user) {
        if (user == null) {
            return Destination.NEEDS_PROFILE;
        }
        Role role = user.roleEnum();
        if (role == null) {
            return Destination.INVALID;
        }
        if (user.isLocked()) {
            return Destination.LOCKED;
        }
        switch (role) {
            case ADMIN:
                return Destination.ADMIN;
            case OWNER:
                OwnerStatus s = user.ownerStatusEnum();
                if (s == OwnerStatus.PENDING) {
                    return Destination.OWNER_PENDING;
                }
                return s == OwnerStatus.REJECTED ? Destination.OWNER_REJECTED : Destination.OWNER;
            default:
                return Destination.PLAYER;
        }
    }

    /** Ba màn trạng thái dùng chung một Activity (AccountStatusActivity). */
    public static boolean isStatusScreen(Destination d) {
        return d == Destination.LOCKED || d == Destination.OWNER_PENDING || d == Destination.OWNER_REJECTED;
    }
}
