package vn.edu.hau.sporthub.notify;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;

import org.junit.Test;

public class RemindersSyncTest {
    @Test
    public void syncIsNeededUntilItSucceedsAndAgainAfterSignOut() {
        Reminders.cancelAll();               // trạng thái đầu: chưa đồng bộ
        assertTrue(Reminders.needsSync());
        assertTrue(Reminders.needsSync());   // hỏi nhiều lần (ví dụ lần trước lỗi mạng) vẫn cần đồng bộ
        Reminders.sync(Collections.emptyList());
        assertFalse(Reminders.needsSync());
        Reminders.cancelAll();               // đăng xuất: người sau cần đồng bộ lịch của họ
        assertTrue(Reminders.needsSync());
    }
}
