package vn.edu.hau.datsan.ui.common;

import android.app.Activity;
import android.content.Intent;

import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.ui.auth.LoginActivity;
import vn.edu.hau.datsan.ui.owner.OwnerMainActivity;
import vn.edu.hau.datsan.ui.player.PlayerMainActivity;

/** Chuyển tới màn chính theo vai trò và xoá các màn trước đó khỏi ngăn xếp. */
public final class Navigator {
    private Navigator() {
    }

    public static void openHome(Activity from, Role role) {
        Class<?> target = role == Role.OWNER ? OwnerMainActivity.class : PlayerMainActivity.class;
        from.startActivity(new Intent(from, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        from.finish();
    }

    public static void openLogin(Activity from) {
        from.startActivity(new Intent(from, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        from.finish();
    }
}
