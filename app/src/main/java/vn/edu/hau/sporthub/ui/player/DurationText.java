package vn.edu.hau.sporthub.ui.player;

import android.content.Context;

import vn.edu.hau.sporthub.R;

/** Thời lượng một lượt đặt: "1 giờ 30 phút", "2 giờ", "30 phút" (chuỗi lấy từ strings.xml). */
public final class DurationText {
    private DurationText() {
    }

    /** {giờ, phút}. Lớp thuần để kiểm thử; format() chọn chuỗi theo phần khác 0. */
    public static int[] parts(int minutes) {
        return new int[]{minutes / 60, minutes % 60};
    }

    public static String format(Context ctx, int minutes) {
        int[] p = parts(minutes);
        if (p[0] == 0) {
            return ctx.getString(R.string.duration_minutes, p[1]);
        }
        if (p[1] == 0) {
            return ctx.getString(R.string.duration_hours, p[0]);
        }
        return ctx.getString(R.string.duration_hours_minutes, p[0], p[1]);
    }
}
