package vn.edu.hau.sporthub.ui.common;

import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

/**
 * Chống crash khi bấm hai lần thật nhanh: lần bấm đầu đã đổi màn (đồng bộ), lần thứ hai gọi action
 * từ màn mới, nơi action đó không tồn tại, nên NavController ném IllegalArgumentException.
 */
public final class SafeNav {
    private SafeNav() {
    }

    public static boolean isAt(@Nullable NavDestination current, @IdRes int destinationId) {
        return current != null && current.getId() == destinationId;
    }

    /** Chỉ điều hướng khi fragment vẫn đang ở màn fromId; nếu không thì bỏ qua. */
    public static void navigate(Fragment from, @IdRes int fromId, @IdRes int actionId, @Nullable Bundle args) {
        NavController nav = NavHostFragment.findNavController(from);
        if (isAt(nav.getCurrentDestination(), fromId)) {
            nav.navigate(actionId, args);
        }
    }
}
