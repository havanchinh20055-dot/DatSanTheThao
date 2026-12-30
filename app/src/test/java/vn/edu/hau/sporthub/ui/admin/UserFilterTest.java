package vn.edu.hau.sporthub.ui.admin;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.junit.Test;

import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;

public class UserFilterTest {
    private static User user(String name, String email, Role role) {
        User u = new User(name, email, "0912345678", role);
        u.uid = email;
        return u;
    }

    private static User owner(String name, String status, long submitted) {
        User u = user(name, name + "@x.vn", Role.OWNER);
        u.ownerStatus = status;
        u.submittedAt = new Date(submitted);
        return u;
    }

    private static List<User> sample() {
        User locked = user("Lê Cường", "cuong@x.vn", Role.PLAYER);
        locked.accountStatus = "LOCKED";
        return Arrays.asList(
                user("Trần Bình", "binh@x.vn", Role.PLAYER),
                user("An Admin", "admin@x.vn", Role.ADMIN),
                locked,
                owner("Đỗ Dũng", "PENDING", 10),
                user("Hỏng", "bad@x.vn", Role.PLAYER));
    }

    private static String names(List<User> users) {
        StringBuilder sb = new StringBuilder();
        for (User u : users) {
            sb.append(sb.length() == 0 ? "" : ",").append(u.fullName);
        }
        return sb.toString();
    }

    @Test
    public void allSkipsAdminAndSortsByName() {
        List<User> in = sample();
        in.get(4).role = "superadmin";
        assertEquals("Đỗ Dũng,Lê Cường,Trần Bình", names(UserFilter.apply(in, null, UserFilter.Kind.ALL)));
        assertEquals(3, UserFilter.countMembers(in));
    }

    @Test
    public void chipsFilterByRoleAndLock() {
        List<User> in = sample();
        assertEquals("Hỏng,Lê Cường,Trần Bình", names(UserFilter.apply(in, "", UserFilter.Kind.PLAYER)));
        assertEquals("Đỗ Dũng", names(UserFilter.apply(in, "", UserFilter.Kind.OWNER)));
        assertEquals("Lê Cường", names(UserFilter.apply(in, "", UserFilter.Kind.LOCKED)));
    }

    @Test
    public void searchIgnoresAccentsAndMatchesEmail() {
        List<User> in = sample();
        assertEquals("Đỗ Dũng", names(UserFilter.apply(in, "do dung", UserFilter.Kind.ALL)));
        assertEquals("Trần Bình", names(UserFilter.apply(in, "BINH@", UserFilter.Kind.ALL)));
        assertEquals("", names(UserFilter.apply(in, "admin", UserFilter.Kind.ALL)));
    }

    @Test
    public void ownersByStatusNewestFirst() {
        List<User> in = Arrays.asList(
                owner("Cũ", "PENDING", 100),
                owner("Mới", "PENDING", 300),
                owner("Duyệt", "APPROVED", 200),
                owner("Cũ không trạng thái", null, 50));
        assertEquals("Mới,Cũ", names(UserFilter.owners(in, OwnerStatus.PENDING)));
        // Hồ sơ cũ không có ownerStatus coi như đã duyệt (dữ liệu trước khi có vai trò Admin).
        assertEquals("Duyệt,Cũ không trạng thái", names(UserFilter.owners(in, OwnerStatus.APPROVED)));
        assertEquals(2, UserFilter.pendingCount(in));
    }
}
