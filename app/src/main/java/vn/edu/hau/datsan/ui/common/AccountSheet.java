package vn.edu.hau.datsan.ui.common;

import android.app.Dialog;
import android.os.Bundle;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputLayout;

/** Nền chung cho các sheet nhập liệu ở trang Tài khoản: mở hết cỡ, né bàn phím, báo kết quả về trang. */
abstract class AccountSheet extends BottomSheetDialogFragment {
    static final String REQUEST = "account_changed";
    static final String KEY_MESSAGE = "message";

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        BottomSheetDialog d = (BottomSheetDialog) super.onCreateDialog(state);
        d.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        d.getBehavior().setSkipCollapsed(true);
        if (d.getWindow() != null) {
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        return d;
    }

    /** Gửi thông báo về AccountFragment rồi đóng sheet. */
    void done(String message) {
        Bundle r = new Bundle();
        r.putString(KEY_MESSAGE, message);
        getParentFragmentManager().setFragmentResult(REQUEST, r);
        dismiss();
    }

    static void focusFirstError(TextInputLayout... fields) {
        for (TextInputLayout f : fields) {
            if (f.getError() != null) {
                if (f.getEditText() != null) f.getEditText().requestFocus();
                return;
            }
        }
    }
}
