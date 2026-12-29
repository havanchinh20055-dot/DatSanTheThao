package vn.edu.hau.sporthub.ui.common;

import android.text.Editable;
import android.text.TextWatcher;

/** TextWatcher chỉ cần biết "chữ vừa đổi" (ví dụ để xóa dòng báo lỗi dưới ô khi người dùng gõ lại). */
public final class SimpleTextWatcher implements TextWatcher {
    private final Runnable onChanged;

    public SimpleTextWatcher(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
    }

    @Override
    public void afterTextChanged(Editable s) {
        onChanged.run();
    }
}
