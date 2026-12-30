package vn.edu.hau.sporthub.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;

/**
 * Chip trạng thái (TextView kiểu Widget.SportHub.StatusPill) cho vai trò, trạng thái tài khoản, trạng thái
 * duyệt và trạng thái hiển thị của sân. Cùng bảng màu với StatusPill của lượt đặt.
 */
public final class Pill {
    public enum Tone { OK, WAIT, BAD, INFO, NEUTRAL }

    private Pill() {
    }

    public static void set(TextView pill, @StringRes int label, Tone tone) {
        @ColorRes int fg;
        @ColorRes int bg;
        switch (tone) {
            case OK:
                fg = R.color.sh_ok_fg;
                bg = R.color.sh_ok_bg;
                break;
            case WAIT:
                fg = R.color.sh_wait_fg;
                bg = R.color.sh_wait_bg;
                break;
            case BAD:
                fg = R.color.sh_bad_fg;
                bg = R.color.sh_bad_bg;
                break;
            case INFO:
                fg = R.color.sh_info_fg;
                bg = R.color.sh_info_bg;
                break;
            default:
                fg = R.color.sh_text_secondary;
                bg = R.color.sh_segment_bg;
                break;
        }
        Context ctx = pill.getContext();
        pill.setText(label);
        pill.setTextColor(ContextCompat.getColor(ctx, fg));
        pill.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bg)));
        pill.setVisibility(View.VISIBLE);
    }

    /** Vai trò: Người chơi (xám) / Chủ sân (xanh dương) / Admin (màu nhấn). */
    public static void role(TextView pill, User u) {
        Role r = u.roleEnum();
        if (r == Role.OWNER) {
            set(pill, R.string.auth_role_owner, Tone.INFO);
        } else if (r == Role.ADMIN) {
            set(pill, R.string.role_admin, Tone.OK);
        } else {
            set(pill, R.string.auth_role_player, Tone.NEUTRAL);
        }
    }

    /** Trạng thái tài khoản: Hoạt động / Bị khoá. */
    public static void account(TextView pill, User u) {
        if (u.isLocked()) {
            set(pill, R.string.account_locked_chip, Tone.BAD);
        } else {
            set(pill, R.string.account_active_chip, Tone.OK);
        }
    }

    /** Trạng thái duyệt hồ sơ chủ sân: Chờ duyệt / Đã duyệt / Từ chối. */
    public static void ownerStatus(TextView pill, OwnerStatus s) {
        switch (s) {
            case PENDING:
                set(pill, R.string.owner_status_pending, Tone.WAIT);
                break;
            case REJECTED:
                set(pill, R.string.owner_status_rejected, Tone.BAD);
                break;
            default:
                set(pill, R.string.owner_status_approved, Tone.OK);
        }
    }

    /** Sân của chủ sân: Đang hiện / Admin đã ẩn / Tạm ẩn. Sân đã xóa thì ẩn chip. */
    public static void court(TextView pill, Court c) {
        switch (c.visibility()) {
            case VISIBLE:
                set(pill, R.string.court_visible, Tone.OK);
                break;
            case HIDDEN_BY_ADMIN:
                set(pill, R.string.court_hidden_admin, Tone.BAD);
                break;
            case HIDDEN_BY_SYSTEM:
                set(pill, R.string.court_hidden_system, Tone.NEUTRAL);
                break;
            default:
                pill.setVisibility(View.GONE);
        }
    }
}
