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
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.data.repo.UserRepository;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Sửa họ tên và số điện thoại. Email chỉ để xem (dùng khôi phục mật khẩu). */
public class EditProfileSheet extends AccountSheet {
    public static final String TAG = "edit_profile";

    private TextInputLayout name;
    private TextInputLayout phone;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.sheet_edit_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        User u = ServiceLocator.users().findById(new SessionManager(requireContext()).userId());
        if (u == null) {
            dismissAllowingStateLoss();
            return;
        }
        name = v.findViewById(R.id.nameLayout);
        phone = v.findViewById(R.id.phoneLayout);
        TextInputLayout email = v.findViewById(R.id.emailLayout);
        if (state == null) {
            Forms.setText(name, u.fullName);
            Forms.setText(phone, u.phone);
        }
        Forms.setText(email, u.email);
        Forms.clearErrorsOnEdit(name, phone);
        if (phone.getEditText() != null) {
            phone.getEditText().setOnEditorActionListener((tv, id, e) -> {
                if (id == EditorInfo.IME_ACTION_DONE) {
                    save(u);
                    return true;
                }
                return false;
            });
        }
        v.findViewById(R.id.saveButton).setOnClickListener(x -> save(u));
    }

    private void save(User u) {
        String n = Forms.text(name).trim();
        String p = Forms.text(phone);
        Map<AccountForms.Field, AccountForms.Error> errors = AccountForms.validateProfile(n, p);
        name.setError(null);
        phone.setError(null);
        AccountForms.Error ne = errors.get(AccountForms.Field.NAME);
        if (ne == AccountForms.Error.REQUIRED) Forms.error(name, getString(R.string.err_name_empty));
        else if (ne == AccountForms.Error.TOO_LONG) {
            Forms.error(name, getString(R.string.acc_err_name_long, AccountForms.NAME_MAX));
        }
        if (errors.containsKey(AccountForms.Field.PHONE)) Forms.error(phone, getString(R.string.err_phone_invalid));
        if (!errors.isEmpty()) {
            focusFirstError(name, phone);
            return;
        }
        if (ServiceLocator.users().updateProfile(u.id, n, p) == UserRepository.RegisterResult.PHONE_TAKEN) {
            Forms.error(phone, getString(R.string.err_phone_taken));
            focusFirstError(phone);
            return;
        }
        done(getString(R.string.acc_profile_saved));
    }
}
