package vn.edu.hau.datsan.ui.common;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputLayout;

import java.util.Map;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Đổi mật khẩu: nhập mật khẩu hiện tại, mật khẩu mới và nhập lại. */
public class ChangePasswordSheet extends AccountSheet {
    public static final String TAG = "change_password";

    private TextInputLayout current;
    private TextInputLayout next;
    private TextInputLayout confirm;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.sheet_change_password, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        current = v.findViewById(R.id.currentLayout);
        next = v.findViewById(R.id.newLayout);
        confirm = v.findViewById(R.id.confirmLayout);
        Forms.clearErrorsOnEdit(current, next, confirm);
        if (confirm.getEditText() != null) {
            confirm.getEditText().setOnEditorActionListener((tv, id, e) -> {
                if (id == EditorInfo.IME_ACTION_DONE) {
                    save();
                    return true;
                }
                return false;
            });
        }
        v.findViewById(R.id.saveButton).setOnClickListener(x -> save());
    }

    private void save() {
        String cur = Forms.text(current);
        String nw = Forms.text(next);
        String cf = Forms.text(confirm);
        current.setError(null);
        next.setError(null);
        confirm.setError(null);
        Map<AccountForms.Field, AccountForms.Error> errors = AccountForms.validatePassword(cur, nw, cf);
        if (errors.containsKey(AccountForms.Field.CURRENT)) {
            Forms.error(current, getString(R.string.acc_err_current_empty));
        }
        AccountForms.Error ne = errors.get(AccountForms.Field.NEW);
        if (ne == AccountForms.Error.TOO_SHORT) Forms.error(next, getString(R.string.err_password_short));
        else if (ne == AccountForms.Error.SAME_AS_OLD) Forms.error(next, getString(R.string.acc_err_same_password));
        AccountForms.Error ce = errors.get(AccountForms.Field.CONFIRM);
        if (ce == AccountForms.Error.REQUIRED) Forms.error(confirm, getString(R.string.acc_err_confirm_empty));
        else if (ce == AccountForms.Error.MISMATCH) Forms.error(confirm, getString(R.string.err_password_mismatch));
        if (!errors.isEmpty()) {
            focusFirstError(current, next, confirm);
            return;
        }
        long id = new SessionManager(requireContext()).userId();
        if (!ServiceLocator.users().changePassword(id, cur, nw)) {
            Forms.error(current, getString(R.string.err_wrong_password));
            focusFirstError(current);
            return;
        }
        done(getString(R.string.acc_password_changed));
    }
}
