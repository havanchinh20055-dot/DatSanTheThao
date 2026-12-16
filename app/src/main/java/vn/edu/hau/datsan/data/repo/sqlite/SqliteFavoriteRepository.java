package vn.edu.hau.datsan.data.repo.sqlite;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.repo.FavoriteRepository;

public class SqliteFavoriteRepository implements FavoriteRepository {
    private final SQLiteOpenHelper helper;

    public SqliteFavoriteRepository(SQLiteOpenHelper helper) {
        this.helper = helper;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    @Override
    public boolean toggle(long userId, long courtId) {
        if (isFavorite(userId, courtId)) {
            db().delete("favorites", "user_id = ? AND court_id = ?", Rows.args(userId, courtId));
            return false;
        }
        ContentValues v = new ContentValues();
        v.put("user_id", userId);
        v.put("court_id", courtId);
        v.put("created_at", System.currentTimeMillis());
        db().insertWithOnConflict("favorites", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        return true;
    }

    @Override
    public boolean isFavorite(long userId, long courtId) {
        try (Cursor c = db().rawQuery("SELECT 1 FROM favorites WHERE user_id = ? AND court_id = ?",
                Rows.args(userId, courtId))) {
            return c.moveToFirst();
        }
    }

    @Override
    public List<Court> list(long userId) {
        List<Court> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT c." + Rows.COURT_COLS.replace(", ", ", c.")
                        + " FROM favorites f JOIN courts c ON c.id = f.court_id"
                        + " WHERE f.user_id = ? AND c.is_deleted = 0 ORDER BY f.created_at DESC, c.id",
                Rows.args(userId))) {
            while (c.moveToNext()) list.add(Rows.court(c));
        }
        return list;
    }
}
