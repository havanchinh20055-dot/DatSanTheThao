package vn.edu.hau.datsan.data.model;

import java.util.List;

/** Số liệu trang Tổng quan của chủ sân. */
public class TodaySummary {
    public long revenue;
    public long revenueLastWeekSameDay;
    /** Số lượt đặt hôm nay (không tính đã hủy). */
    public int bookingCount;
    /** Số lượt đã check-in trong các lượt đã tới giờ. */
    public int checkedIn;
    /** Số lượt đã tới giờ bắt đầu (để hiện "đã đến 4/6"). */
    public int dueCount;
    /** Các lượt chưa kết thúc hôm nay, theo giờ. */
    public List<BookingDetails> upcoming;
}
