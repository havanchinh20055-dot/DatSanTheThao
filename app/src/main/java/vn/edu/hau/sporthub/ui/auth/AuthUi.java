package vn.edu.hau.sporthub.ui.auth;

import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Map;

/** Mấy thao tác giao diện lặp lại ở các màn đăng nhập/đăng ký. */
final class AuthUi {
    private AuthUi() {
    }

    /** Hiện lỗi dưới ô nhập (hoặc xóa lỗi cũ nếu ô đó đã hợp lệ). */
    static void showError(TextInputLayout layout, Map<AccountForms.Field, Integer> errors,
                          AccountForms.Field field) {
        Integer res = errors.get(field);
        layout.setError(res == null ? null : layout.getContext().getString(res));
    }

    static void snackbar(View anchor, @StringRes int message) {
        Snackbar.make(anchor, message, Snackbar.LENGTH_LONG).show();
    }

    static String text(@Nullable CharSequence s) {
        return s == null ? "" : s.toString();
    }

    static void setEnabled(boolean enabled, View... views) {
        for (View v : views) {
            v.setEnabled(enabled);
        }
    }
}
