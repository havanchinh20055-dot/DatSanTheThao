package vn.edu.hau.datsan.ui.common;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Hiển thị tràn viền: thêm khoảng đệm bằng thanh hệ thống (và bàn phím) cho view. */
public final class EdgeInsets {
    private EdgeInsets() {
    }

    /** Đệm trên + dưới (thanh trạng thái, thanh điều hướng, bàn phím). */
    public static void padSystemBars(View v, boolean top, boolean bottom) {
        final int l = v.getPaddingLeft();
        final int t = v.getPaddingTop();
        final int r = v.getPaddingRight();
        final int b = v.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(v, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(l + bars.left, t + (top ? bars.top : 0), r + bars.right,
                    b + (bottom ? Math.max(bars.bottom, ime.bottom) : 0));
            return insets;
        });
    }
}
