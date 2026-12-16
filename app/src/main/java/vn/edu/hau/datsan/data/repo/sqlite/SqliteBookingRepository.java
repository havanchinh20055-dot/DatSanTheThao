package vn.edu.hau.datsan.data.repo.sqlite;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.BookingStatus;
import vn.edu.hau.datsan.data.model.CheckInResult;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.data.repo.BookingRepository;
import vn.edu.hau.datsan.data.repo.CourtRepository;
import vn.edu.hau.datsan.data.repo.UserRepository;
import vn.edu.hau.datsan.util.PriceCalculator;
import vn.edu.hau.datsan.util.TimeRules;

public class SqliteBookingRepository implements BookingRepository {
    private final SQLiteOpenHelper helper;
    private final CourtRepository courts;
    private final UserRepository users;

    public SqliteBookingRepository(SQLiteOpenHelper helper, CourtRepository courts, UserRepository users) {
        this.helper = helper;
        this.courts = courts;
        this.users = users;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    static long millis(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private List<Booking> query(String where, String... args) {
        List<Booking> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT " + Rows.BOOKING_COLS + " FROM bookings WHERE " + where, args)) {
            while (c.moveToNext()) list.add(Rows.booking(c));
        }
        return list;
    }

    /** Ghép sân và người đặt vào lượt đặt (có bộ nhớ đệm trong một lần gọi). */
    private List<BookingDetails> details(List<Booking> bookings) {
        Map<Long, Court> courtCache = new HashMap<>();
        Map<Long, User> userCache = new HashMap<>();
        List<BookingDetails> out = new ArrayList<>(bookings.size());
        for (Booking b : bookings) {
            Court c = courtCache.get(b.courtId);
            if (c == null) {
                c = courts.findById(b.courtId);
                courtCache.put(b.courtId, c);
            }
            User u = userCache.get(b.userId);
            if (u == null) {
                u = users.findById(b.userId);
                userCache.put(b.userId, u);
            }
            out.add(new BookingDetails(b, c, u));
        }
        return out;
    }

    @Override
    public List<Booking> activeForCourtOnDate(long courtId, LocalDate d) {
        return query("court_id = ? AND date = ? AND status != 'CANCELLED' ORDER BY start_hour",
                String.valueOf(courtId), d.toString());
    }

    @Override
    public BookStatus book(long userId, Court court, LocalDate d, int startHour, int endHour, LocalDateTime now) {
        if (startHour < TimeRules.OPEN_HOUR || endHour > TimeRules.CLOSE_HOUR || startHour >= endHour) {
            return BookStatus.CONFLICT;
        }
        // Repository là chốt cuối: thẻ xác nhận có thể mở từ lúc khung còn trống rồi để lâu mới bấm.
        if (!TimeRules.isBookable(d, startHour, now)) return BookStatus.PAST;
        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            Court fresh = courts.findById(court.id);
            if (fresh == null || !fresh.open || fresh.deleted) return BookStatus.COURT_CLOSED;
            for (Booking b : activeForCourtOnDate(court.id, d)) {
                if (TimeRules.overlaps(startHour, endHour, b.startHour, b.endHour)) {
                    return BookStatus.CONFLICT;
                }
            }
            ContentValues v = new ContentValues();
            v.put("court_id", court.id);
            v.put("user_id", userId);
            v.put("date", d.toString());
            v.put("start_hour", startHour);
            v.put("end_hour", endHour);
            v.put("total_price", PriceCalculator.totalPrice(startHour, endHour, fresh.priceNormal, fresh.pricePeak));
            v.put("status", BookingStatus.BOOKED.name());
            v.put("created_at", System.currentTimeMillis());
            db.insertOrThrow("bookings", null, v);
            db.setTransactionSuccessful();
            return BookStatus.OK;
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public List<BookingDetails> forUser(long userId) {
        return details(query("user_id = ? ORDER BY date DESC, start_hour DESC", String.valueOf(userId)));
    }

    @Override
    public BookingDetails findDetails(long bookingId) {
        List<BookingDetails> list = details(query("id = ?", String.valueOf(bookingId)));
        return list.isEmpty() ? null : list.get(0);
    }

    private Booking find(long bookingId) {
        List<Booking> list = query("id = ?", String.valueOf(bookingId));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public boolean cancel(long bookingId, Role by, LocalDateTime now) {
        Booking b = find(bookingId);
        if (b == null || b.status != BookingStatus.BOOKED) return false;
        boolean allowed = by == Role.PLAYER
                ? TimeRules.canCancel(b.date, b.startHour, now)
                : !TimeRules.isSlotPast(b.date, b.startHour, now);
        if (!allowed) return false;
        ContentValues v = new ContentValues();
        v.put("status", BookingStatus.CANCELLED.name());
        v.put("cancelled_by", by.name());
        v.put("cancelled_at", millis(now));
        return db().update("bookings", v, "id = ? AND status = 'BOOKED'", new String[]{String.valueOf(bookingId)}) == 1;
    }

    private void markCheckedIn(long bookingId, LocalDateTime now) {
        ContentValues v = new ContentValues();
        v.put("status", BookingStatus.CHECKED_IN.name());
        v.put("checked_in_at", millis(now));
        db().update("bookings", v, "id = ?", new String[]{String.valueOf(bookingId)});
    }

    @Override
    public CheckInResult checkIn(long userId, long courtId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        List<Booking> list = query("user_id = ? AND court_id = ? AND date = ? AND status != 'CANCELLED'"
                + " ORDER BY start_hour", String.valueOf(userId), String.valueOf(courtId), today.toString());
        Booking already = null;
        Booking early = null;
        for (Booking b : list) {
            TimeRules.CheckInState s = TimeRules.checkInState(b.date, b.startHour, b.endHour, now);
            if (s == TimeRules.CheckInState.ENDED) continue;
            if (b.status == BookingStatus.BOOKED && s == TimeRules.CheckInState.OPEN) {
                markCheckedIn(b.id, now);
                return new CheckInResult(CheckInResult.Outcome.SUCCESS, findDetails(b.id), null);
            }
            if (b.status == BookingStatus.CHECKED_IN && already == null) already = b;
            if (b.status == BookingStatus.BOOKED && s == TimeRules.CheckInState.TOO_EARLY && early == null) early = b;
        }
        if (already != null) {
            return new CheckInResult(CheckInResult.Outcome.ALREADY, findDetails(already.id), null);
        }
        if (early != null) {
            return new CheckInResult(CheckInResult.Outcome.TOO_EARLY, findDetails(early.id),
                    TimeRules.checkInOpensAt(early.date, early.startHour));
        }
        return new CheckInResult(CheckInResult.Outcome.NONE, null, null);
    }

    @Override
    public boolean ownerCheckIn(long bookingId, LocalDateTime now) {
        Booking b = find(bookingId);
        if (b == null || b.status != BookingStatus.BOOKED) return false;
        if (TimeRules.checkInState(b.date, b.startHour, b.endHour, now) != TimeRules.CheckInState.OPEN) return false;
        markCheckedIn(bookingId, now);
        return true;
    }

    @Override
    public List<BookingDetails> forOwnerOnDate(long ownerId, LocalDate d) {
        List<Booking> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT b." + Rows.BOOKING_COLS.replace(", ", ", b.")
                        + " FROM bookings b JOIN courts c ON c.id = b.court_id"
                        + " WHERE c.owner_id = ? AND b.date = ? AND b.status != 'CANCELLED'"
                        + " ORDER BY b.start_hour, b.court_id",
                Rows.args(ownerId, d))) {
            while (c.moveToNext()) list.add(Rows.booking(c));
        }
        return details(list);
    }

    private boolean[] freeHoursToday(long courtId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        boolean[] free = new boolean[TimeRules.CLOSE_HOUR];
        for (int h = TimeRules.OPEN_HOUR; h < TimeRules.CLOSE_HOUR; h++) {
            free[h] = !TimeRules.isSlotPast(today, h, now);
        }
        for (Booking b : activeForCourtOnDate(courtId, today)) {
            for (int h = b.startHour; h < b.endHour && h < free.length; h++) free[h] = false;
        }
        return free;
    }

    @Override
    public int freeSlotsToday(long courtId, LocalDateTime now) {
        int n = 0;
        for (boolean f : freeHoursToday(courtId, now)) if (f) n++;
        return n;
    }

    @Override
    public Integer nextFreeHourToday(long courtId, LocalDateTime now) {
        boolean[] free = freeHoursToday(courtId, now);
        for (int h = TimeRules.OPEN_HOUR; h < free.length; h++) if (free[h]) return h;
        return null;
    }
}
