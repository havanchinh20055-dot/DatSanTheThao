package vn.edu.hau.sporthub.ui.common;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Hỗ trợ hiển thị tràn viền (edge-to-edge): app vẽ cả dưới thanh trạng thái và thanh điều hướng,
 * nên phải tự chừa khoảng trống để nội dung không bị che.
 */
public final class SystemBarInsets {
    private SystemBarInsets() {
    }

    /**
     * Đệm phía trên (thanh trạng thái, tai thỏ) và hai bên cho màn hình gốc.
     * Không đệm phía dưới: BottomNavigationView của Material tự chừa chỗ cho thanh điều hướng,
     * nếu đệm thêm ở đây thì khoảng trống bị nhân đôi.
     */
    public static void padTopAndSides(View root) {
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom);
            // Hai bên đã được đệm ở đây, nên trừ đi trước khi chuyển xuống view con; phần dưới giữ nguyên
            // để BottomNavigationView tự chừa chỗ cho thanh điều hướng. Nếu không trừ, khi xoay ngang với
            // thanh điều hướng 3 nút nằm bên cạnh, thanh tab sẽ bị đệm hai lần.
            return insets.inset(bars.left, 0, bars.right, 0);
        });
    }

    /**
     * Đệm cả bốn phía, dùng cho các màn form không có thanh tab dưới.
     * Phía dưới lấy max(thanh điều hướng, bàn phím): khi bàn phím mở, form được đẩy lên và
     * vẫn cuộn tới được nút cuối cùng.
     */
    public static void padAll(View root) {
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(left + bars.left, top + bars.top, right + bars.right,
                    bottom + Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /**
     * Chỉ đệm phía dưới = max(thanh điều hướng, bàn phím). Dùng cho màn con trong Player/OwnerActivity
     * (thanh tab đã ẩn), vì Activity chỉ đệm phía trên và hai bên.
     */
    public static void padBottom(View root) {
        final int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                    bottom + Math.max(nav.bottom, ime.bottom));
            return insets;
        });
    }
}
