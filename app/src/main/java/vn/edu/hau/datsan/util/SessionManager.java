package vn.edu.hau.datsan.util;

import android.content.Context;
import android.content.SharedPreferences;

import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.User;

/** Lưu phiên đăng nhập trong SharedPreferences để lần sau mở app vào thẳng. */
public class SessionManager {
    private static final String PREFS = "session";
    private static final String KEY_USER = "user_id";
    private static final String KEY_ROLE = "role";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void login(User u) {
        prefs.edit().putLong(KEY_USER, u.id).putString(KEY_ROLE, u.role.name()).apply();
    }

    /** @return -1 nếu chưa đăng nhập. */
    public long userId() {
        return prefs.getLong(KEY_USER, -1);
    }

    public Role role() {
        String r = prefs.getString(KEY_ROLE, null);
        return r == null ? null : Role.valueOf(r);
    }

    public void logout() {
        prefs.edit().clear().apply();
    }
}
