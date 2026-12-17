package vn.edu.hau.sporthub.ui.settings;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.fragment.NavHostFragment;

/**
 * Màn con (sửa thông tin, đổi mật khẩu) báo kết quả về màn Tài khoản qua SavedStateHandle của màn trước,
 * để màn Tài khoản hiện Snackbar sau khi quay về (như KEY_BOOKED của màn chi tiết sân).
 */
final class AccountMessage {
    static final String KEY = "account_message";

    private AccountMessage() {
    }

    /** Gọi từ màn con trước khi quay về. */
    static void send(Fragment from, int messageRes) {
        NavBackStackEntry prev = NavHostFragment.findNavController(from).getPreviousBackStackEntry();
        if (prev != null) {
            prev.getSavedStateHandle().set(KEY, messageRes);
        }
    }

    /** Gọi từ màn Tài khoản trong onResume: lấy rồi xóa, 0 nếu không có. */
    static int take(Fragment account) {
        NavBackStackEntry cur = NavHostFragment.findNavController(account).getCurrentBackStackEntry();
        if (cur == null) {
            return 0;
        }
        SavedStateHandle h = cur.getSavedStateHandle();
        Integer res = h.remove(KEY);
        return res == null ? 0 : res;
    }
}
