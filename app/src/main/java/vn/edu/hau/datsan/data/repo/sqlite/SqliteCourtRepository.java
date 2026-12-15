package vn.edu.hau.datsan.data.repo.sqlite;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.datsan.data.model.Amenity;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.repo.CourtRepository;
import vn.edu.hau.datsan.util.PasswordHasher;
import vn.edu.hau.datsan.util.QrPayload;

public class SqliteCourtRepository implements CourtRepository {
    private final SQLiteOpenHelper helper;

    public SqliteCourtRepository(SQLiteOpenHelper helper) {
        this.helper = helper;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    private List<Court> query(String where, String... args) {
        List<Court> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT " + Rows.COURT_COLS + " FROM courts WHERE " + where, args)) {
            while (c.moveToNext()) list.add(Rows.court(c));
        }
        return list;
    }

    @Override
    public List<Court> listForPlayer() {
        return query("is_open = 1 AND is_deleted = 0 ORDER BY rating DESC, id");
    }

    @Override
    public List<Court> listByOwner(long ownerId) {
        return query("owner_id = ? AND is_deleted = 0 ORDER BY id", String.valueOf(ownerId));
    }

    @Override
    public Court findById(long id) {
        List<Court> list = query("id = ?", String.valueOf(id));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public Court findByQr(QrPayload p) {
        if (p == null) return null;
        List<Court> list = query("id = ? AND qr_token = ? AND is_deleted = 0", String.valueOf(p.courtId), p.token);
        return list.isEmpty() ? null : list.get(0);
    }

    /** Chuỗi ngẫu nhiên 16 ký tự hex để mã QR không đoán được từ id. */
    public static String newQrToken() {
        return PasswordHasher.newSalt().substring(0, 16);
    }

    private static ContentValues values(Court c) {
        ContentValues v = new ContentValues();
        v.put("owner_id", c.ownerId);
        v.put("name", c.name.trim());
        v.put("sport", c.sport.name());
        v.put("court_type", c.courtType);
        v.put("address", c.address.trim());
        v.put("district", c.district);
        v.put("price_normal", c.priceNormal);
        v.put("price_peak", c.pricePeak);
        v.put("amenities", Amenity.join(c.amenities));
        v.put("image_path", c.imagePath);
        v.put("is_open", c.open ? 1 : 0);
        return v;
    }

    @Override
    public long insert(Court c) {
        ContentValues v = values(c);
        c.qrToken = newQrToken();
        v.put("qr_token", c.qrToken);
        v.put("rating", c.rating);
        v.put("rating_count", c.ratingCount);
        v.put("created_at", System.currentTimeMillis());
        c.id = db().insertOrThrow("courts", null, v);
        return c.id;
    }

    @Override
    public void update(Court c) {
        db().update("courts", values(c), "id = ?", Rows.args(c.id));
    }

    @Override
    public void setOpen(long id, boolean open) {
        db().execSQL("UPDATE courts SET is_open = ? WHERE id = ?", new Object[]{open ? 1 : 0, id});
    }

    @Override
    public boolean softDelete(long id, LocalDateTime now) {
        String today = now.toLocalDate().toString();
        try (Cursor c = db().rawQuery("SELECT 1 FROM bookings WHERE court_id = ? AND status = 'BOOKED'"
                        + " AND (date > ? OR (date = ? AND end_hour > ?)) LIMIT 1",
                Rows.args(id, today, today, now.getHour()))) {
            if (c.moveToFirst()) return false;
        }
        db().execSQL("UPDATE courts SET is_deleted = 1, is_open = 0 WHERE id = ?", new Object[]{id});
        return true;
    }
}
