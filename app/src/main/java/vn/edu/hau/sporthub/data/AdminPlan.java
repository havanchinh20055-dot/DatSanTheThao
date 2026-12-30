package vn.edu.hau.sporthub.data;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import vn.edu.hau.sporthub.data.model.AccountStatus;
import vn.edu.hau.sporthub.data.model.ActivityType;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;

/**
 * Nghiệp vụ của Admin (Kế hoạch mục Phân quyền): thao tác nào được làm với ai, và sân nào phải ẩn / hiện lại.
 * Lớp thuần Java, không gọi Firebase, nên có unit test; AdminRepository ghi kết quả bằng một WriteBatch.
 *
 * Quy tắc ẩn/hiện sân:
 * - Sân hiddenBy = system chỉ hiện lại khi chủ sân vừa ĐÃ DUYỆT vừa KHÔNG BỊ KHOÁ.
 * - Sân hiddenBy = admin không bao giờ tự hiện lại; chỉ công tắc của Admin bật lại được.
 * - Sân chủ sân đã xóa không bao giờ đổi.
 */
public final class AdminPlan {

    public enum Action {
        /** Duyệt hồ sơ chờ duyệt, hoặc duyệt lại hồ sơ bị từ chối. */
        APPROVE,
        /** Từ chối hồ sơ chờ duyệt (bắt buộc có lý do). */
        REJECT,
        /** Thu hồi duyệt một chủ sân đã duyệt (bắt buộc có lý do). */
        REVOKE,
        LOCK,
        UNLOCK
    }

    /** Một sân cần đổi: active mới và hiddenBy mới (null = xoá trường). */
    public static final class CourtChange {
        public final String courtId;
        public final boolean active;
        @Nullable
        public final String hiddenBy;

        CourtChange(String courtId, boolean active, @Nullable String hiddenBy) {
            this.courtId = courtId;
            this.active = active;
            this.hiddenBy = hiddenBy;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof CourtChange)) {
                return false;
            }
            CourtChange c = (CourtChange) o;
            return active == c.active && courtId.equals(c.courtId) && Objects.equals(hiddenBy, c.hiddenBy);
        }

        @Override
        public int hashCode() {
            return Objects.hash(courtId, active, hiddenBy);
        }
    }

    public static final int REASON_MAX = 300;

    private AdminPlan() {
    }

    /** Thao tác có làm được với tài khoản này không. Admin không thao tác trên chính mình hay Admin khác. */
    public static boolean allowed(Action action, User target, String adminUid) {
        Role role = target.roleEnum();
        if (role == null || role == Role.ADMIN || adminUid.equals(target.uid)) {
            return false;
        }
        boolean owner = role == Role.OWNER;
        OwnerStatus os = target.ownerStatusEnum();
        switch (action) {
            case APPROVE:
                return owner && os != OwnerStatus.APPROVED;
            case REJECT:
                return owner && os == OwnerStatus.PENDING;
            case REVOKE:
                return owner && os == OwnerStatus.APPROVED;
            case LOCK:
                return !target.isLocked();
            default:
                return target.isLocked();
        }
    }

    /** Từ chối và thu hồi bắt buộc có lý do. */
    public static boolean needsReason(Action action) {
        return action == Action.REJECT || action == Action.REVOKE;
    }

    /** Lý do hợp lệ: không rỗng sau khi bỏ khoảng trắng, tối đa REASON_MAX ký tự (khớp luật bảo mật). */
    public static boolean validReason(@Nullable String reason) {
        String r = reason == null ? "" : reason.trim();
        return !r.isEmpty() && r.length() <= REASON_MAX;
    }

    /** Các sân phải đổi khi làm thao tác này với chủ sân (người chơi thì không có sân nào). */
    public static List<CourtChange> courtChanges(Action action, User target, List<Court> courts) {
        if (target.roleEnum() != Role.OWNER) {
            return new ArrayList<>();
        }
        switch (action) {
            case APPROVE:
                // Duyệt người đang bị khoá: chưa hiện sân, đợi mở khoá
                return target.isLocked() ? new ArrayList<>() : showSystemHidden(courts);
            case REJECT:
            case REVOKE:
            case LOCK:
                return hideVisible(courts);
            default: // UNLOCK: chỉ hiện lại khi hồ sơ đã duyệt
                return target.ownerStatusEnum() == OwnerStatus.APPROVED ? showSystemHidden(courts) : new ArrayList<>();
        }
    }

    /** Công tắc Hiện/Ẩn sân chỉ dùng được khi chủ sân đang hoạt động bình thường (đã duyệt, không bị khoá). */
    public static boolean canToggleCourts(User owner) {
        return owner.roleEnum() == Role.OWNER && owner.ownerStatusEnum() == OwnerStatus.APPROVED
                && owner.accountStatusEnum() == AccountStatus.ACTIVE;
    }

    /** Admin bật/tắt một sân: tắt = hiddenBy admin; bật = hiện, bỏ hiddenBy. Sân đã xóa thì không đổi (null). */
    @Nullable
    public static CourtChange toggle(Court court, boolean visible) {
        if (court.visibility() == Court.Visibility.DELETED) {
            return null;
        }
        return visible ? new CourtChange(court.id, true, null) : new CourtChange(court.id, false, Court.HIDDEN_BY_ADMIN);
    }

    public static ActivityType activityType(Action action) {
        switch (action) {
            case APPROVE:
                return ActivityType.OWNER_APPROVED;
            case REJECT:
                return ActivityType.OWNER_REJECTED;
            case REVOKE:
                return ActivityType.OWNER_REVOKED;
            case LOCK:
                return ActivityType.USER_LOCKED;
            default:
                return ActivityType.USER_UNLOCKED;
        }
    }

    /** Ẩn tự động mọi sân đang hiện. */
    static List<CourtChange> hideVisible(List<Court> courts) {
        List<CourtChange> out = new ArrayList<>();
        for (Court c : courts) {
            if (c.visibility() == Court.Visibility.VISIBLE) {
                out.add(new CourtChange(c.id, false, Court.HIDDEN_BY_SYSTEM));
            }
        }
        return out;
    }

    /** Hiện lại các sân bị ẩn tự động; sân Admin ẩn và sân đã xóa giữ nguyên. */
    static List<CourtChange> showSystemHidden(List<Court> courts) {
        List<CourtChange> out = new ArrayList<>();
        for (Court c : courts) {
            if (c.visibility() == Court.Visibility.HIDDEN_BY_SYSTEM) {
                out.add(new CourtChange(c.id, true, null));
            }
        }
        return out;
    }
}
