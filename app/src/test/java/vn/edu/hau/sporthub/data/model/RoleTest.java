package vn.edu.hau.sporthub.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class RoleTest {
    @Test
    public void roundTripsKeys() {
        assertEquals(Role.OWNER, Role.fromKey("owner"));
        assertEquals("player", Role.PLAYER.key());
        assertNull(Role.fromKey("admin"));
        assertNull(Role.fromKey(null));
    }
}
