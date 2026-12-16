package vn.edu.hau.datsan.data.repo.sqlite;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.BookingStatus;
import vn.edu.hau.datsan.data.model.CourtRevenue;
import vn.edu.hau.datsan.data.model.TodaySummary;
import vn.edu.hau.datsan.data.repo.BookingRepository;
import vn.edu.hau.datsan.data.repo.StatsRepository;
import vn.edu.hau.datsan.stats.DateRange;
import vn.edu.hau.datsan.stats.StatsPeriod;
import vn.edu.hau.datsan.util.TimeRules;

public class SqliteStatsRepository implements StatsRepository {
    /** Số giờ mở cửa mỗi ngày (06:00–23:00). */
    private static final int HOURS_PER_DAY = TimeRules.CLOSE_HOUR - TimeRules.OPEN_HOUR;
    private static final String OWNER_JOIN = " FROM bookings b JOIN courts c ON c.id = b.court_id"
            + " WHERE c.owner_id = ? AND b.date BETWEEN ? AND ?";

    private final SQLiteOpenHelper helper;
    private final BookingRepository bookings;

    public SqliteStatsRepository(SQLiteOpenHelper helper, BookingRepository bookings) {
        this.helper = helper;
        this.bookings = bookings;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    private long scalar(String sql, String... args) {
        try (Cursor c = db().rawQuery(sql, args)) {
            return c.moveToFirst() && !c.isNull(0) ? c.getLong(0) : 0;
        }
    }

    @Override
    public long revenue(long ownerId, DateRange r) {
        return scalar("SELECT SUM(b.total_price)" + OWNER_JOIN + " AND b.status = 'CHECKED_IN'",
                Rows.args(ownerId, r.start, r.end));
    }

    @Override
    public long[] revenueSeries(long ownerId, StatsPeriod.Kind k, LocalDate today) {
        DateRange r;
        long[] out;
        switch (k) {
            case WEEK:
                r = StatsPeriod.current(k, today);
                out = new long[7];
                break;
            case MONTH:
                r = new DateRange(today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()));
                out = new long[today.lengthOfMonth()];
                break;
            default:
                r = new DateRange(today.withDayOfYear(1), today.withDayOfYear(today.lengthOfYear()));
                out = new long[12];
                break;
        }
        try (Cursor c = db().rawQuery("SELECT b.date, SUM(b.total_price)" + OWNER_JOIN
                        + " AND b.status = 'CHECKED_IN' GROUP BY b.date",
                Rows.args(ownerId, r.start, r.end))) {
            while (c.moveToNext()) {
                LocalDate d = LocalDate.parse(c.getString(0));
                int i;
                if (k == StatsPeriod.Kind.WEEK) {
                    i = (int) (d.toEpochDay() - r.start.toEpochDay());
                } else if (k == StatsPeriod.Kind.MONTH) {
                    i = d.getDayOfMonth() - 1;
                } else {
                    i = d.getMonthValue() - 1;
                }
                out[i] += c.getLong(1);
            }
        }
        return out;
    }

    @Override
    public List<CourtRevenue> ranking(long ownerId, DateRange r) {
        List<CourtRevenue> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT c.id, c.name, c.is_deleted, COALESCE(SUM(CASE WHEN"
                        + " b.status = 'CHECKED_IN' AND b.date BETWEEN ? AND ? THEN b.total_price END), 0) AS rev"
                        + " FROM courts c LEFT JOIN bookings b ON b.court_id = c.id"
                        + " WHERE c.owner_id = ? GROUP BY c.id"
                        + " HAVING c.is_deleted = 0 OR rev > 0 ORDER BY rev DESC, c.id",
                Rows.args(r.start, r.end, ownerId))) {
            while (c.moveToNext()) {
                list.add(new CourtRevenue(c.getLong(0), c.getString(1), c.getInt(2) == 1, c.getLong(3)));
            }
        }
        return list;
    }

    @Override
    public double occupancy(long ownerId, DateRange r) {
        long courts = scalar("SELECT COUNT(*) FROM courts WHERE owner_id = ? AND is_deleted = 0",
                Rows.args(ownerId));
        long capacity = courts * HOURS_PER_DAY * r.days();
        if (capacity <= 0) return 0;
        long hours = scalar("SELECT SUM(b.end_hour - b.start_hour)" + OWNER_JOIN + " AND b.status != 'CANCELLED'",
                Rows.args(ownerId, r.start, r.end));
        return Math.min(1.0, hours / (double) capacity);
    }

    @Override
    public double absenceRate(long ownerId, DateRange r, LocalDateTime now) {
        int checked = 0;
        int absent = 0;
        try (Cursor c = db().rawQuery("SELECT b.date, b.end_hour, b.status" + OWNER_JOIN
                        + " AND b.status != 'CANCELLED'",
                Rows.args(ownerId, r.start, r.end))) {
            while (c.moveToNext()) {
                LocalDate d = LocalDate.parse(c.getString(0));
                if (!TimeRules.hasEnded(d, c.getInt(1), now)) continue;
                if (BookingStatus.CHECKED_IN.name().equals(c.getString(2))) checked++;
                else absent++;
            }
        }
        int total = checked + absent;
        return total == 0 ? 0 : absent / (double) total;
    }

    @Override
    public TodaySummary today(long ownerId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        TodaySummary s = new TodaySummary();
        s.revenue = revenue(ownerId, new DateRange(today, today));
        LocalDate lastWeek = today.minusDays(7);
        s.revenueLastWeekSameDay = revenue(ownerId, new DateRange(lastWeek, lastWeek));
        List<BookingDetails> all = bookings.forOwnerOnDate(ownerId, today);
        s.bookingCount = all.size();
        s.upcoming = new ArrayList<>();
        for (BookingDetails d : all) {
            Booking b = d.booking;
            if (TimeRules.isSlotPast(b.date, b.startHour, now)) {
                s.dueCount++;
                if (b.status == BookingStatus.CHECKED_IN) s.checkedIn++;
            }
            if (!TimeRules.hasEnded(b.date, b.endHour, now)) s.upcoming.add(d);
        }
        return s;
    }
}
