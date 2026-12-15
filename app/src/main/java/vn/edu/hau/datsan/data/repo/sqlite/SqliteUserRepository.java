package vn.edu.hau.datsan.data.repo.sqlite;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.SecureRandom;
import java.util.Locale;

import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.data.repo.UserRepository;
import vn.edu.hau.datsan.util.PasswordHasher;
import vn.edu.hau.datsan.util.TextNormalizer;

public class SqliteUserRepository implements UserRepository {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final SQLiteOpenHelper helper;

    public SqliteUserRepository(SQLiteOpenHelper helper) {
        this.helper = helper;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    @Override
    public RegisterResult register(String fullName, String phone, String email, String password, Role role) {
        String p = TextNormalizer.normalizePhone(phone);
        String e = TextNormalizer.normalizeEmail(email);
        if (exists("phone = ?", p, -1)) return RegisterResult.PHONE_TAKEN;
        if (exists("email = ?", e, -1)) return RegisterResult.EMAIL_TAKEN;
        String salt = PasswordHasher.newSalt();
        ContentValues v = new ContentValues();
        v.put("full_name", fullName.trim());
        v.put("phone", p);
        v.put("email", e);
        v.put("password_hash", PasswordHasher.hash(password, salt));
        v.put("password_salt", salt);
        v.put("role", role.name());
        v.put("created_at", System.currentTimeMillis());
        db().insertOrThrow("users", null, v);
        return RegisterResult.OK;
    }

    private boolean exists(String where, String value, long exceptId) {
        try (Cursor c = db().rawQuery("SELECT 1 FROM users WHERE " + where + " AND id != ? LIMIT 1",
                Rows.args(value, exceptId))) {
            return c.moveToFirst();
        }
    }

    @Override
    public User login(String phoneOrEmail, String password) {
        User u = findByLogin(phoneOrEmail);
        if (u == null) return null;
        try (Cursor c = db().rawQuery("SELECT password_hash, password_salt FROM users WHERE id = ?",
                Rows.args(u.id))) {
            if (!c.moveToFirst()) return null;
            return PasswordHasher.verify(password, c.getString(1), c.getString(0)) ? u : null;
        }
    }

    @Override
    public User findByLogin(String phoneOrEmail) {
        if (phoneOrEmail == null) return null;
        String key = phoneOrEmail.trim();
        String where;
        if (key.contains("@")) {
            where = "email = ?";
            key = TextNormalizer.normalizeEmail(key);
        } else {
            where = "phone = ?";
            key = TextNormalizer.normalizePhone(key);
        }
        return queryOne("SELECT " + Rows.USER_COLS + " FROM users WHERE " + where, key);
    }

    @Override
    public User findById(long id) {
        return queryOne("SELECT " + Rows.USER_COLS + " FROM users WHERE id = ?", String.valueOf(id));
    }

    private User queryOne(String sql, String arg) {
        try (Cursor c = db().rawQuery(sql, new String[]{arg})) {
            return c.moveToFirst() ? Rows.user(c) : null;
        }
    }

    @Override
    public RegisterResult updateProfile(long id, String fullName, String phone) {
        String p = TextNormalizer.normalizePhone(phone);
        if (exists("phone = ?", p, id)) return RegisterResult.PHONE_TAKEN;
        ContentValues v = new ContentValues();
        v.put("full_name", fullName.trim());
        v.put("phone", p);
        db().update("users", v, "id = ?", Rows.args(id));
        return RegisterResult.OK;
    }

    @Override
    public boolean changePassword(long id, String oldPw, String newPw) {
        try (Cursor c = db().rawQuery("SELECT password_hash, password_salt FROM users WHERE id = ?",
                Rows.args(id))) {
            if (!c.moveToFirst() || !PasswordHasher.verify(oldPw, c.getString(1), c.getString(0))) {
                return false;
            }
        }
        setPassword(id, newPw);
        return true;
    }

    private static String codeHash(long userId, String code) {
        return PasswordHasher.hash(code, "reset:" + userId);
    }

    @Override
    public String createResetCode(long userId, long nowMillis) {
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        ContentValues v = new ContentValues();
        v.put("user_id", userId);
        v.put("code_hash", codeHash(userId, code));
        v.put("expires_at", nowMillis + RESET_CODE_TTL_MILLIS);
        v.put("attempts", 0);
        db().insertWithOnConflict("password_resets", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        return code;
    }

    @Override
    public ResetCheck verifyResetCode(long userId, String code, long nowMillis) {
        String hash;
        long expiresAt;
        int attempts;
        try (Cursor c = db().rawQuery(
                "SELECT code_hash, expires_at, attempts FROM password_resets WHERE user_id = ?",
                Rows.args(userId))) {
            if (!c.moveToFirst()) return ResetCheck.EXPIRED;
            hash = c.getString(0);
            expiresAt = c.getLong(1);
            attempts = c.getInt(2);
        }
        if (attempts >= RESET_MAX_ATTEMPTS) return ResetCheck.TOO_MANY;
        if (nowMillis > expiresAt) return ResetCheck.EXPIRED;
        if (code != null && hash.equals(codeHash(userId, code.trim()))) return ResetCheck.OK;
        attempts++;
        db().execSQL("UPDATE password_resets SET attempts = ? WHERE user_id = ?", new Object[]{attempts, userId});
        return attempts >= RESET_MAX_ATTEMPTS ? ResetCheck.TOO_MANY : ResetCheck.WRONG;
    }

    @Override
    public void setPassword(long userId, String newPw) {
        String salt = PasswordHasher.newSalt();
        ContentValues v = new ContentValues();
        v.put("password_hash", PasswordHasher.hash(newPw, salt));
        v.put("password_salt", salt);
        db().update("users", v, "id = ?", Rows.args(userId));
        db().delete("password_resets", "user_id = ?", Rows.args(userId));
    }
}
