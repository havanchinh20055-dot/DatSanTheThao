package vn.edu.hau.sporthub.ui.admin;

import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.ui.owner.OwnerStats;
import vn.edu.hau.sporthub.util.DateText;

/**
 * Số liệu tab Tổng quan của Admin. Lớp thuần Java (có unit test).
 * Doanh thu 7 ngày tính như Thống kê của chủ sân (chỉ lượt đã check-in), nhưng cộng mọi sân của hệ thống.
 */
public final class AdminOverview {
    /** Người chơi + chủ sân (không tính tài khoản Admin). */
    public final int users;
    public final int pendingOwners;
    public final int visibleCourts;
    /** Lượt đặt có ngày chơi là hôm nay, không tính lượt đã hủy. */
    public final int bookingsToday;
    /** 7 ngày, cũ nhất trước, phần tử cuối là hôm nay. */
    public final OwnerStats week;

    private AdminOverview(int users, int pendingOwners, int visibleCourts, int bookingsToday, OwnerStats week) {
        this.users = users;
        this.pendingOwners = pendingOwners;
        this.visibleCourts = visibleCourts;
        this.bookingsToday = bookingsToday;
        this.week = week;
    }

    public static AdminOverview compute(List<User> users, int visibleCourts, List<Booking> bookings,
                                        LocalDateTime now) {
        String today = DateText.iso(now.toLocalDate());
        int todayCount = 0;
        for (Booking b : bookings) {
            if (today.equals(b.date) && !BookingStatus.CANCELLED.name().equals(b.status)) {
                todayCount++;
            }
        }
        return new AdminOverview(UserFilter.countMembers(users), UserFilter.pendingCount(users), visibleCourts,
                todayCount, OwnerStats.compute(bookings, now));
    }
}
