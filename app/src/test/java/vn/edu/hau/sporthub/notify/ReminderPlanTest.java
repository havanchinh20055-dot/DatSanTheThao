package vn.edu.hau.sporthub.notify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static vn.edu.hau.sporthub.TestBookings.D;
import static vn.edu.hau.sporthub.TestBookings.NOW;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

import vn.edu.hau.sporthub.TestBookings;
import vn.edu.hau.sporthub.data.model.Booking;

public class ReminderPlanTest {
    @Test
    public void remindsThirtyMinutesBefore() {
        Booking b = TestBookings.booking(D, 1080, 1140, "BOOKED");
        assertEquals(D.atTime(17, 30), ReminderPlan.remindAt(b));
        ReminderPlan p = ReminderPlan.plan(Collections.singletonList(b), NOW);
        assertTrue(p.schedule.contains(b));
    }

    @Test
    public void noReminderWhenLessThanThirtyMinutesLeft() {
        Booking b = TestBookings.booking(D, 1050, 1110, "BOOKED");
        ReminderPlan p = ReminderPlan.plan(Collections.singletonList(b), NOW);
        assertFalse(p.schedule.contains(b));
        // Chưa bắt đầu: nếu lời nhắc đang bị máy trì hoãn (Doze) thì để nó chạy, không hủy.
        assertFalse(p.cancel.contains(b.id));
    }

    @Test
    public void bookedBookingThatStartedIsCancelled() {
        Booking b = TestBookings.booking(D, 1020, 1080, "BOOKED"); // 17:00, NOW 17:10
        assertTrue(ReminderPlan.plan(Collections.singletonList(b), NOW).cancel.contains(b.id));
    }

    @Test
    public void midnightBookingRemindsPreviousEvening() {
        Booking b = TestBookings.booking(D.plusDays(1), 0, 60, "BOOKED");
        assertEquals(D.atTime(23, 30), ReminderPlan.remindAt(b));
        assertTrue(ReminderPlan.plan(Collections.singletonList(b), NOW).schedule.contains(b));
    }

    @Test
    public void cancelledAndCheckedInAreCancelled() {
        Booking cancelled = TestBookings.booking(D.plusDays(1), 600, 660, "CANCELLED");
        Booking checkedIn = TestBookings.booking(D, 1020, 1080, "CHECKED_IN");
        ReminderPlan p = ReminderPlan.plan(Arrays.asList(cancelled, checkedIn), NOW);
        assertTrue(p.schedule.isEmpty());
        assertTrue(p.cancel.contains(cancelled.id));
        assertTrue(p.cancel.contains(checkedIn.id));
    }

    @Test
    public void oldHistoryIsIgnored() {
        Booking old = TestBookings.booking(D.minusDays(3), 600, 660, "BOOKED");
        ReminderPlan p = ReminderPlan.plan(Collections.singletonList(old), NOW);
        assertTrue(p.schedule.isEmpty());
        assertTrue(p.cancel.isEmpty());
    }

    @Test
    public void reminderBelongsOnlyToItsUser() {
        assertTrue(ReminderPlan.belongsTo("u1", "u1"));
        assertFalse(ReminderPlan.belongsTo("u2", "u1")); // người khác đăng nhập trên cùng máy
        assertFalse(ReminderPlan.belongsTo(null, "u1"));  // đã đăng xuất
        assertFalse(ReminderPlan.belongsTo("u1", null));  // lịch nhắc không ghi chủ
    }
}
