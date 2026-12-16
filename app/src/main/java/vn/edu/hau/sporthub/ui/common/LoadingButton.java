package vn.edu.hau.sporthub.ui.common;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec;
import com.google.android.material.progressindicator.IndeterminateDrawable;

/** Khi đang gửi yêu cầu: khóa nút (chống bấm hai lần) và hiện vòng xoay nhỏ ngay trong nút. */
public final class LoadingButton {
    private LoadingButton() {
    }

    public static void setLoading(MaterialButton button, boolean loading) {
        button.setEnabled(!loading);
        if (!loading) {
            button.setIcon(null);
            return;
        }
        CircularProgressIndicatorSpec spec = new CircularProgressIndicatorSpec(button.getContext(), null, 0,
                com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall);
        button.setIcon(IndeterminateDrawable.createCircularDrawable(button.getContext(), spec));
    }
}
