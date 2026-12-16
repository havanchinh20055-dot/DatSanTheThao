package vn.edu.hau.datsan.ui.common;

import android.text.Editable;
import android.text.TextWatcher;

import com.google.android.material.textfield.TextInputLayout;

/** Tiện ích nhỏ cho form: lấy chữ, đặt lỗi tại chỗ, tự xoá lỗi khi người dùng sửa. */
public final class Forms {
    private Forms() {
    }

    public static String text(TextInputLayout l) {
        return l.getEditText() == null || l.getEditText().getText() == null
                ? "" : l.getEditText().getText().toString();
    }

    public static void setText(TextInputLayout l, String s) {
        if (l.getEditText() != null) l.getEditText().setText(s);
    }

    /** Đặt lỗi và đưa con trỏ vào ô đó. */
    public static void error(TextInputLayout l, CharSequence message) {
        l.setError(message);
        if (l.getEditText() != null) l.getEditText().requestFocus();
    }

    public static void clearErrorsOnEdit(TextInputLayout... layouts) {
        for (TextInputLayout l : layouts) {
            if (l.getEditText() == null) continue;
            l.getEditText().addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (l.getError() != null) {
                        l.setError(null);
                        l.setErrorEnabled(false);
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }
    }
}
