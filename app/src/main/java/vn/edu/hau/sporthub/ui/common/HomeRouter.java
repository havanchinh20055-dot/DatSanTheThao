package vn.edu.hau.sporthub.ui.common;

import android.app.Activity;
import android.content.Intent;

import vn.edu.hau.sporthub.ui.admin.AdminActivity;
import vn.edu.hau.sporthub.ui.auth.AccountStatusActivity;
import vn.edu.hau.sporthub.ui.auth.AuthActivity;
import vn.edu.hau.sporthub.ui.owner.OwnerActivity;
import vn.edu.hau.sporthub.ui.player.PlayerActivity;

/**
 * Chuyển giữa các khu của app: đăng nhập, người chơi, chủ sân, Admin, và màn trạng thái tài khoản
 * (bị khoá / chờ duyệt / bị từ chối).
 * Luôn xóa back stack: sau khi đăng nhập, bấm Back không quay lại màn đăng nhập;
 * sau khi đăng xuất, bấm Back không quay lại màn của tài khoản cũ.
 */
public final class HomeRouter {
    private HomeRouter() {
    }

    public static void open(Activity from, AccessRoute.Destination destination) {
        switch (destination) {
            case PLAYER:
                start(from, new Intent(from, PlayerActivity.class));
                break;
            case OWNER:
                start(from, new Intent(from, OwnerActivity.class));
                break;
            case ADMIN:
                start(from, new Intent(from, AdminActivity.class));
                break;
            case LOCKED:
            case OWNER_PENDING:
            case OWNER_REJECTED:
                start(from, new Intent(from, AccountStatusActivity.class));
                break;
            case NEEDS_PROFILE:
                openCompleteProfile(from);
                break;
            default:
                openAuth(from);
        }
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
