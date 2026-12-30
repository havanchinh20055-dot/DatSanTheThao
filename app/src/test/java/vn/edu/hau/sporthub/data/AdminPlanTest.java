package vn.edu.hau.sporthub.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import vn.edu.hau.sporthub.data.AdminPlan.Action;
import vn.edu.hau.sporthub.data.AdminPlan.CourtChange;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.User;

public class AdminPlanTest {
    private static final String ADMIN = "admin-uid";

    private static User owner(String account, String status) {
        User u = new User();
        u.uid = "o1";
        u.role = "owner";
        u.accountStatus = account;
        u.ownerStatus = status;
        return u;
    }

    private static Court court(String id, boolean active, String hiddenBy) {
        Court c = new Court();
        c.id = id;
        c.active = active;
        c.hiddenBy = hiddenBy;
        return c;
    }

    /** Một sân đang hiện, một sân Admin ẩn, một sân tạm ẩn, một sân đã xóa. */
    private static List<Court> courts() {
        return Arrays.asList(court("shown", true, null), court("byAdmin", false, Court.HIDDEN_BY_ADMIN),
                court("bySystem", false, Court.HIDDEN_BY_SYSTEM), court("deleted", false, null));
    }

    private static CourtChange change(String id, boolean active, String hiddenBy) {
        return new CourtChange(id, active, hiddenBy);
    }

    @Test
    public void approveShowsOnlySystemHiddenCourts() {
        assertEquals(Collections.singletonList(change("bySystem", true, null)),
                AdminPlan.courtChanges(Action.APPROVE, owner("ACTIVE", "REJECTED"), courts()));
    }

    @Test
    public void approvingALockedOwnerKeepsCourtsHidden() {
        assertTrue(AdminPlan.courtChanges(Action.APPROVE, owner("LOCKED", "REJECTED"), courts()).isEmpty());
    }

    @Test
    public void rejectRevokeAndLockHideVisibleCourtsOnly() {
        List<CourtChange> hide = Collections.singletonList(change("shown", false, Court.HIDDEN_BY_SYSTEM));
        assertEquals(hide, AdminPlan.courtChanges(Action.REJECT, owner("ACTIVE", "PENDING"), courts()));
        assertEquals(hide, AdminPlan.courtChanges(Action.REVOKE, owner("ACTIVE", "APPROVED"), courts()));
        assertEquals(hide, AdminPlan.courtChanges(Action.LOCK, owner("ACTIVE", "APPROVED"), courts()));
    }

    @Test
    public void unlockShowsCourtsOnlyForApprovedOwners() {
        assertEquals(Collections.singletonList(change("bySystem", true, null)),
                AdminPlan.courtChanges(Action.UNLOCK, owner("LOCKED", "APPROVED"), courts()));
        // Thiếu ownerStatus (chủ sân cũ) = đã duyệt
        assertEquals(1, AdminPlan.courtChanges(Action.UNLOCK, owner("LOCKED", null), courts()).size());
        assertTrue(AdminPlan.courtChanges(Action.UNLOCK, owner("LOCKED", "REJECTED"), courts()).isEmpty());
        assertTrue(AdminPlan.courtChanges(Action.UNLOCK, owner("LOCKED", "PENDING"), courts()).isEmpty());
    }

    @Test
    public void playersHaveNoCourtChanges() {
        User p = new User();
        p.uid = "p1";
        p.role = "player";
        assertTrue(AdminPlan.courtChanges(Action.LOCK, p, courts()).isEmpty());
    }

    @Test
    public void actionsFollowTheCurrentStatus() {
        assertTrue(AdminPlan.allowed(Action.APPROVE, owner("ACTIVE", "PENDING"), ADMIN));
        assertTrue(AdminPlan.allowed(Action.APPROVE, owner("ACTIVE", "REJECTED"), ADMIN));
        assertFalse(AdminPlan.allowed(Action.APPROVE, owner("ACTIVE", "APPROVED"), ADMIN));
        assertTrue(AdminPlan.allowed(Action.REJECT, owner("ACTIVE", "PENDING"), ADMIN));
        assertFalse(AdminPlan.allowed(Action.REJECT, owner("ACTIVE", "APPROVED"), ADMIN));
        assertTrue(AdminPlan.allowed(Action.REVOKE, owner("ACTIVE", null), ADMIN));
        assertTrue(AdminPlan.allowed(Action.LOCK, owner("ACTIVE", "APPROVED"), ADMIN));
        assertFalse(AdminPlan.allowed(Action.LOCK, owner("LOCKED", "APPROVED"), ADMIN));
        assertTrue(AdminPlan.allowed(Action.UNLOCK, owner("LOCKED", "APPROVED"), ADMIN));
    }

    @Test
    public void adminCannotActOnItselfOrOtherAdmins() {
        User self = owner("ACTIVE", "APPROVED");
        self.uid = ADMIN;
        assertFalse(AdminPlan.allowed(Action.LOCK, self, ADMIN));
        User other = new User();
        other.uid = "a2";
        other.role = "admin";
        assertFalse(AdminPlan.allowed(Action.LOCK, other, ADMIN));
    }

    @Test
    public void rejectAndRevokeNeedAReason() {
        assertTrue(AdminPlan.needsReason(Action.REJECT));
        assertTrue(AdminPlan.needsReason(Action.REVOKE));
        assertFalse(AdminPlan.needsReason(Action.LOCK));
        assertFalse(AdminPlan.validReason("   "));
        assertFalse(AdminPlan.validReason(null));
        assertTrue(AdminPlan.validReason("Địa chỉ không rõ"));
        assertFalse(AdminPlan.validReason(new String(new char[301]).replace('\0', 'a')));
    }

    @Test
    public void toggleMarksAdminHiddenAndNeverRevivesDeletedCourts() {
        assertEquals(change("shown", false, Court.HIDDEN_BY_ADMIN), AdminPlan.toggle(court("shown", true, null), false));
        assertEquals(change("byAdmin", true, null),
                AdminPlan.toggle(court("byAdmin", false, Court.HIDDEN_BY_ADMIN), true));
        assertNull(AdminPlan.toggle(court("deleted", false, null), true));
    }

    @Test
    public void courtsCanBeToggledOnlyForActiveApprovedOwners() {
        assertTrue(AdminPlan.canToggleCourts(owner("ACTIVE", "APPROVED")));
        assertTrue(AdminPlan.canToggleCourts(owner(null, null)));
        assertFalse(AdminPlan.canToggleCourts(owner("LOCKED", "APPROVED")));
        assertFalse(AdminPlan.canToggleCourts(owner("ACTIVE", "REJECTED")));
    }
}
