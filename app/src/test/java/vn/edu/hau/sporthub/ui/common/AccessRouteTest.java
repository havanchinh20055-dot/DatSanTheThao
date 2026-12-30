package vn.edu.hau.sporthub.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.ui.common.AccessRoute.Destination;

public class AccessRouteTest {
    private static User user(String role, String account, String owner) {
        User u = new User();
        u.role = role;
        u.accountStatus = account;
        u.ownerStatus = owner;
        return u;
    }

    @Test
    public void missingProfileNeedsProfile() {
        assertEquals(Destination.NEEDS_PROFILE, AccessRoute.of(null));
    }

    @Test
    public void unknownRoleIsInvalid() {
        assertEquals(Destination.INVALID, AccessRoute.of(user("boss", null, null)));
    }

    @Test
    public void oldProfilesWithoutNewFieldsKeepWorking() {
        // 8 chủ sân và 4 người chơi demo không có accountStatus / ownerStatus
        assertEquals(Destination.PLAYER, AccessRoute.of(user("player", null, null)));
        assertEquals(Destination.OWNER, AccessRoute.of(user("owner", null, null)));
    }

    @Test
    public void ownerFollowsReviewStatus() {
        assertEquals(Destination.OWNER_PENDING, AccessRoute.of(user("owner", "ACTIVE", "PENDING")));
        assertEquals(Destination.OWNER_REJECTED, AccessRoute.of(user("owner", "ACTIVE", "REJECTED")));
        assertEquals(Destination.OWNER, AccessRoute.of(user("owner", "ACTIVE", "APPROVED")));
    }

    @Test
    public void lockBeatsEverything() {
        assertEquals(Destination.LOCKED, AccessRoute.of(user("owner", "LOCKED", "PENDING")));
        assertEquals(Destination.LOCKED, AccessRoute.of(user("owner", "LOCKED", "APPROVED")));
        assertEquals(Destination.LOCKED, AccessRoute.of(user("player", "LOCKED", null)));
    }

    @Test
    public void adminGoesToAdmin() {
        assertEquals(Destination.ADMIN, AccessRoute.of(user("admin", null, null)));
    }

    @Test
    public void statusScreensAreTheThreeBlockedStates() {
        assertTrue(AccessRoute.isStatusScreen(Destination.LOCKED));
        assertTrue(AccessRoute.isStatusScreen(Destination.OWNER_PENDING));
        assertTrue(AccessRoute.isStatusScreen(Destination.OWNER_REJECTED));
        assertFalse(AccessRoute.isStatusScreen(Destination.OWNER));
        assertFalse(AccessRoute.isStatusScreen(Destination.PLAYER));
    }
}
