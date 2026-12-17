package vn.edu.hau.sporthub.ui.owner;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.util.BookingRules;

/**
 * Thống kê 7 ngày gần nhất của chủ sân, tính cả hôm nay (spec mục 7):
 * doanh thu chỉ tính lượt đã check-in (trả tiền tại sân); số lượt không tính lượt hủy;
 * tỉ lệ check-in = đã check-in ÷ (đã check-in + không đến), chỉ xét lượt đã kết thúc. Lớp thuần Java.
 */
public final class OwnerStats {
    public static final int DAYS = 7;

    /** 7 ngày, cũ nhất trước, phần tử cuối là hôm nay. */
    public final LocalDate[] days;
    public final long[] revenue;
    public final int[] bookings;
    public final long totalRevenue;
    public final int totalBookings;
    /** Lượt đã kết thúc và đã check-in. */
    public final int checkedIn;
    /** Lượt đã kết thúc mà không check-in. */
    public final int noShow;
    /** Tỉ lệ check-in (%, làm tròn); -1 khi chưa có lượt nào kết thúc. */
    public final int ratePercent;

    private OwnerStats(LocalDate[] days, long[] revenue, int[] bookings, int checkedIn, int noShow) {
        this.days = days;
        this.revenue = revenue;
        this.bookings = bookings;
        long r = 0;
        int n = 0;
        for (int i = 0; i < DAYS; i++) {
            r += revenue[i];
            n += bookings[i];
        }
        this.totalRevenue = r;
        this.totalBookings = n;
        this.checkedIn = checkedIn;
        this.noShow = noShow;
        int ended = checkedIn + noShow;
        this.ratePercent = ended == 0 ? -1 : (int) Math.round(100.0 * checkedIn / ended);
    }

    public static OwnerStats compute(List<Booking> all, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        LocalDate first = today.minusDays(DAYS - 1);
        LocalDate[] days = new LocalDate[DAYS];
        for (int i = 0; i < DAYS; i++) {
            days[i] = first.plusDays(i);
        }
        long[] revenue = new long[DAYS];
        int[] bookings = new int[DAYS];
        int checkedIn = 0;
        int noShow = 0;
        for (Booking b : all) {
            if (b.date == null || BookingStatus.CANCELLED.name().equals(b.status)) {
                continue;
            }
            LocalDate d = b.localDate();
            if (d.isBefore(first) || d.isAfter(today)) {
                continue;
            }
            int i = (int) (d.toEpochDay() - first.toEpochDay());
            bookings[i]++;
            boolean in = BookingStatus.CHECKED_IN.name().equals(b.status);
            if (in) {
                revenue[i] += b.totalPrice;
            }
            if (BookingRules.hasEnded(b, now)) {
                if (in) {
                    checkedIn++;
                } else {
                    noShow++;
                }
            }
        }
        return new OwnerStats(days, revenue, bookings, checkedIn, noShow);
    }
}
