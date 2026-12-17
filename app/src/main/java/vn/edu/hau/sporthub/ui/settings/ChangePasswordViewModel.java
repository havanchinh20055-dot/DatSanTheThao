package vn.edu.hau.sporthub.ui.settings;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AccountForms;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Đổi mật khẩu: xác thực lại bằng mật khẩu hiện tại rồi đặt mật khẩu mới (spec mục 7). */
public class ChangePasswordViewModel extends ViewModel {
    private final MutableLiveData<Map<AccountForms.Field, Integer>> errors =
            new MutableLiveData<>(Collections.emptyMap());
    /** Kết quả, dùng một lần. Lỗi sai mật khẩu hiện tại hiện ở ô (errors), không qua đây. */
    private final MutableLiveData<UiState<Boolean>> result = new MutableLiveData<>();

    public LiveData<Map<AccountForms.Field, Integer>> errors() {
        return errors;
    }

    public LiveData<UiState<Boolean>> result() {
        return result;
    }

    public void save(String current, String next, String confirm) {
        UiState<Boolean> s = result.getValue();
        if (s != null && s.status == UiState.Status.LOADING) {
            return;
        }
        Map<AccountForms.Field, Integer> e = AccountForms.validateChangePassword(current, next, confirm);
        errors.setValue(e);
        if (!e.isEmpty()) {
            return;
        }
        result.setValue(UiState.loading());
        ServiceLocator.auth().changePassword(current, next, ResultCallback.of(
                v -> result.setValue(UiState.success(true)),
                ex -> {
                    int msg = AuthErrors.messageForReauth(ex);
                    if (msg == R.string.err_current_password_wrong) {
                        Map<AccountForms.Field, Integer> field = new LinkedHashMap<>();
                        field.put(AccountForms.Field.CURRENT, msg);
                        errors.setValue(field);
                        result.setValue(null);
                    } else {
                        result.setValue(UiState.error(msg));
                    }
                }));
    }

    public void resultShown() {
        result.setValue(null);
    }
}
