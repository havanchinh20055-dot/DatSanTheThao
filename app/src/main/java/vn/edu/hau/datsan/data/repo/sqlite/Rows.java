package vn.edu.hau.datsan.data.repo.sqlite;

import android.database.Cursor;

import java.time.LocalDate;

import vn.edu.hau.datsan.data.model.Amenity;
import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingStatus;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.Sport;
import vn.edu.hau.datsan.data.model.User;

/** Đọc một dòng Cursor thành model. */
final class Rows {
    static final String USER_COLS = "id, full_name, phone, email, role";
    static final String COURT_COLS = "id, owner_id, name, sport, court_type, address, district, price_normal,"
            + " price_peak, amenities, image_path, rating, rating_count, is_open, is_deleted, qr_token";
    static final String BOOKING_COLS = "id, court_id, user_id, date, start_hour, end_hour, total_price, status,"
            + " cancelled_by, created_at, checked_in_at, cancelled_at";

    private Rows() {
    }

    static User user(Cursor c) {
        return new User(c.getLong(0), c.getString(1), c.getString(2), c.getString(3),
                Role.valueOf(c.getString(4)));
    }

    static Court court(Cursor c) {
        Court x = new Court();
        x.id = c.getLong(0);
        x.ownerId = c.getLong(1);
        x.name = c.getString(2);
        x.sport = Sport.valueOf(c.getString(3));
        x.courtType = c.getString(4);
        x.address = c.getString(5);
        x.district = c.getString(6);
        x.priceNormal = c.getInt(7);
        x.pricePeak = c.getInt(8);
        x.amenities = Amenity.parse(c.getString(9));
        x.imagePath = c.getString(10);
        x.rating = c.isNull(11) ? 0 : c.getDouble(11);
        x.ratingCount = c.isNull(12) ? 0 : c.getInt(12);
        x.open = c.getInt(13) == 1;
        x.deleted = c.getInt(14) == 1;
        x.qrToken = c.getString(15);
        return x;
    }

    static Booking booking(Cursor c) {
        Booking b = new Booking();
        b.id = c.getLong(0);
        b.courtId = c.getLong(1);
        b.userId = c.getLong(2);
        b.date = LocalDate.parse(c.getString(3));
        b.startHour = c.getInt(4);
        b.endHour = c.getInt(5);
        b.totalPrice = c.getInt(6);
        b.status = BookingStatus.valueOf(c.getString(7));
        b.cancelledBy = c.isNull(8) ? null : Role.valueOf(c.getString(8));
        b.createdAt = c.isNull(9) ? null : c.getLong(9);
        b.checkedInAt = c.isNull(10) ? null : c.getLong(10);
        b.cancelledAt = c.isNull(11) ? null : c.getLong(11);
        return b;
    }

    static String[] args(Object... values) {
        String[] out = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = String.valueOf(values[i]);
        }
        return out;
    }
}
