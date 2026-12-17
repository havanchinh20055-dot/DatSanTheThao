package vn.edu.hau.sporthub.ui.settings;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AccountForms;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;
import vn.edu.hau.sporthub.util.TextNormalizer;

/** Sửa họ tên và số điện thoại (spec mục 7). Email và vai trò chỉ hiện, không sửa. */
public class EditProfileViewModel extends ViewModel {
    private final MutableLiveData<UiState<User>> user = new MutableLiveData<>();
    private final MutableLiveData<Map<AccountForms.Field, Integer>> errors =
            new MutableLiveData<>(Collections.emptyMap());
    /** Kết quả lưu, dùng một lần: màn hình gọi saveShown() sau khi xử lý. */
    private final MutableLiveData<UiState<Boolean>> save = new MutableLiveData<>();
    /** Đã điền sẵn dữ liệu vào ô nhập chưa (xoay màn hình thì ô tự giữ chữ đang gõ). */
    private boolean prefilled;

    public EditProfileViewModel() {
        load();
    }

    public LiveData<UiState<User>> user() {
        return user;
    }

    public LiveData<Map<AccountForms.Field, Integer>> errors() {
        return errors;
    }

    public LiveData<UiState<Boolean>> save() {
        return save;
    }

    /** true đúng một lần: lần đầu có dữ liệu thì màn hình điền vào ô. */
    public boolean takePrefill() {
        if (prefilled) {
            return false;
        }
        prefilled = true;
        return true;
    }

    public void load() {
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            user.setValue(UiState.error(R.string.err_generic));
            return;
        }
        user.setValue(UiState.loading());
        ServiceLocator.users().get(uid, ResultCallback.of(
                u -> user.setValue(u == null ? UiState.error(R.string.err_generic) : UiState.success(u)),
                e -> user.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void save(String name, String phone) {
        UiState<Boolean> s = save.getValue();
        UiState<User> u = user.getValue();
        if ((s != null && s.status == UiState.Status.LOADING) || u == null || u.data == null) {
            return;
        }
        Map<AccountForms.Field, Integer> e = AccountForms.validateProfile(name, phone, u.data.roleEnum());
        errors.setValue(e);
        if (!e.isEmpty()) {
            return;
        }
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            save.setValue(UiState.error(R.string.err_generic));
            return;
        }
        save.setValue(UiState.loading());
        ServiceLocator.users().updateProfile(uid, name.trim(), TextNormalizer.normalizePhone(phone),
                ResultCallback.of(v -> save.setValue(UiState.success(true)),
                        ex -> save.setValue(UiState.error(AuthErrors.messageFor(ex)))));
    }

    public void saveShown() {
        save.setValue(null);
    }
}
