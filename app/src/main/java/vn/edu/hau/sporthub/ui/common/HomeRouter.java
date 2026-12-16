package vn.edu.hau.sporthub.ui.common;

import android.app.Activity;
import android.content.Intent;

import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.ui.auth.AuthActivity;
import vn.edu.hau.sporthub.ui.owner.OwnerActivity;
import vn.edu.hau.sporthub.ui.player.PlayerActivity;

/**
 * Chuyển giữa ba khu của app: đăng nhập, người chơi, chủ sân.
 * Luôn xóa back stack: sau khi đăng nhập, bấm Back không quay lại màn đăng nhập;
 * sau khi đăng xuất, bấm Back không quay lại màn của tài khoản cũ.
 */
public final class HomeRouter {
    private HomeRouter() {
    }

    public static void open(Activity from, Role role) {
        Class<?> target = role == Role.OWNER ? OwnerActivity.class : PlayerActivity.class;
        start(from, new Intent(from, target));
    }

    public static void openAuth(Activity from) {
        start(from, new Intent(from, AuthActivity.class));
    }

    /** Tài khoản đã đăng nhập nhưng chưa có hồ sơ users/{uid} (đăng ký bị dở). */
    public static void openCompleteProfile(Activity from) {
        start(from, new Intent(from, AuthActivity.class).putExtra(AuthActivity.EXTRA_COMPLETE_PROFILE, true));
    }

    private static void start(Activity from, Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }
}
