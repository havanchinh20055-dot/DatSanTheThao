package vn.edu.hau.datsan.data.repo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.datsan.data.model.CourtRevenue;
import vn.edu.hau.datsan.data.model.TodaySummary;
import vn.edu.hau.datsan.stats.DateRange;
import vn.edu.hau.datsan.stats.StatsPeriod;

/** Số liệu thống kê của chủ sân. Doanh thu chỉ tính lượt đã check-in, theo ngày chơi. */
public interface StatsRepository {
    long revenue(long ownerId, DateRange r);

    /** WEEK: 7 ngày gần nhất; MONTH: mỗi ngày của tháng này; YEAR: 12 tháng của năm nay. */
    long[] revenueSeries(long ownerId, StatsPeriod.Kind k, LocalDate today);

    /** Xếp hạng sân theo doanh thu, gồm cả sân đã xoá có doanh thu trong kỳ. */
    List<CourtRevenue> ranking(long ownerId, DateRange r);

    /** Giờ đã đặt (không huỷ) ÷ (số sân chưa xoá × 17 × số ngày của kỳ). */
    double occupancy(long ownerId, DateRange r);

    /** Vắng mặt ÷ (đã check-in + vắng mặt), chỉ xét lượt đã kết thúc. */
    double absenceRate(long ownerId, DateRange r, LocalDateTime now);

    TodaySummary today(long ownerId, LocalDateTime now);
}
