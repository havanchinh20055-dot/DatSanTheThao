package vn.edu.hau.sporthub.ui.admin;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.util.TextNormalizer;

/** Lọc danh sách người dùng cho tab Người dùng và Duyệt chủ sân. Lớp thuần Java (có unit test). */
public final class UserFilter {
    /** Chip lọc ở tab Người dùng. */
    public enum Kind { ALL, PLAYER, OWNER, LOCKED }

    private UserFilter() {
    }

    /**
     * Tìm theo tên hoặc email (không phân biệt dấu, hoa thường) và lọc theo chip. Không liệt kê tài khoản Admin.
     * Sắp theo tên.
     */
    public static List<User> apply(List<User> users, @Nullable String query, Kind kind) {
        String q = TextNormalizer.normalize(query);
        List<User> out = new ArrayList<>();
        for (User u : users) {
            Role r = u.roleEnum();
            if (r == null || r == Role.ADMIN) {
                continue;
            }
            if ((kind == Kind.PLAYER && r != Role.PLAYER) || (kind == Kind.OWNER && r != Role.OWNER)
                    || (kind == Kind.LOCKED && !u.isLocked())) {
                continue;
            }
            if (!q.isEmpty() && !TextNormalizer.normalize(u.fullName).contains(q)
                    && !TextNormalizer.normalize(u.email).contains(q)) {
                continue;
            }
            out.add(u);
        }
        Collections.sort(out, Comparator.comparing(u -> TextNormalizer.normalize(u.fullName)));
        return out;
    }

    /** Chủ sân theo trạng thái duyệt, hồ sơ gửi gần nhất lên đầu. */
    public static List<User> owners(List<User> users, OwnerStatus status) {
        List<User> out = new ArrayList<>();
        for (User u : users) {
            if (u.roleEnum() == Role.OWNER && u.ownerStatusEnum() == status) {
                out.add(u);
            }
        }
        Collections.sort(out, (a, b) -> Long.compare(time(b.submittedOrCreated()), time(a.submittedOrCreated())));
        return out;
    }

    public static int pendingCount(List<User> users) {
        return owners(users, OwnerStatus.PENDING).size();
    }

    /** Người chơi và chủ sân (không tính Admin, không tính hồ sơ hỏng). */
    public static int countMembers(List<User> users) {
        int n = 0;
        for (User u : users) {
            Role r = u.roleEnum();
            if (r == Role.PLAYER || r == Role.OWNER) {
                n++;
            }
        }
        return n;
    }

    private static long time(@Nullable Date d) {
        return d == null ? 0 : d.getTime();
    }
}
