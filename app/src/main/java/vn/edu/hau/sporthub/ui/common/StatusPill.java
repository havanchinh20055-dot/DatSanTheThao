package vn.edu.hau.sporthub.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;

/** Nhãn trạng thái của một lượt đặt (Đã đặt / Đã check-in / Đã hủy / Không đến), dùng chung cho các danh sách. */
public final class StatusPill {
    private StatusPill() {
    }

    public static void bind(TextView pill, Booking.Display d) {
        @StringRes int label;
        @ColorRes int fg;
        @ColorRes int bg;
        switch (d) {
            case CHECKED_IN:
                label = R.string.status_checked_in;
                fg = R.color.sh_ok_fg;
                bg = R.color.sh_ok_bg;
                break;
            case CANCELLED:
                label = R.string.status_cancelled;
                fg = R.color.sh_bad_fg;
                bg = R.color.sh_bad_bg;
                break;
            case NO_SHOW:
                label = R.string.status_no_show;
                fg = R.color.sh_text_secondary;
                bg = R.color.sh_chip_bg;
                break;
            default:
                label = R.string.status_booked;
                fg = R.color.sh_wait_fg;
                bg = R.color.sh_wait_bg;
                break;
        }
        Context ctx = pill.getContext();
        pill.setText(label);
        pill.setTextColor(ContextCompat.getColor(ctx, fg));
        pill.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bg)));
    }
}
