package vn.edu.hau.sporthub.ui.auth;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.AuthRepository;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.data.repository.UserRepository;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;
import vn.edu.hau.sporthub.util.TextNormalizer;

/**
 * Đăng nhập rồi đọc hồ sơ để biết vai trò.
 * Kết quả SUCCESS mang User; User null nghĩa là tài khoản chưa có hồ sơ (phải hoàn tất hồ sơ).
 * ViewModel sống qua lần xoay màn hình, nên yêu cầu đang chạy không bị mất.
 */
public class LoginViewModel extends ViewModel {
    private final AuthRepository auth = ServiceLocator.auth();
    private final UserRepository users = ServiceLocator.users();

    private final MutableLiveData<Map<AccountForms.Field, Integer>> fieldErrors =
            new MutableLiveData<>(Collections.emptyMap());
    /** null = chưa làm gì (hoặc kết quả đã được màn hình xử lý). */
    private final MutableLiveData<UiState<User>> state = new MutableLiveData<>();

    public LiveData<Map<AccountForms.Field, Integer>> fieldErrors() {
        return fieldErrors;
    }

    public LiveData<UiState<User>> state() {
        return state;
    }

    public void signIn(String email, String password) {
        if (isLoading()) {
            return; // bấm hai lần: chỉ gửi một yêu cầu
        }
        Map<AccountForms.Field, Integer> errors = AccountForms.validateLogin(email, password);
        fieldErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        state.setValue(UiState.loading());
        auth.signIn(TextNormalizer.normalizeEmail(email), password, ResultCallback.of(
                uid -> users.get(uid, ResultCallback.of(this::onProfile, this::onError)),
                this::onError));
    }

    /** Màn hình gọi sau khi đã hiện lỗi hoặc đã chuyển màn, để không xử lý lại khi xoay. */
    public void consumed() {
        state.setValue(null);
    }

    private void onProfile(@Nullable User user) {
        if (user != null && user.roleEnum() == null) {
            state.setValue(UiState.error(R.string.err_generic)); // hồ sơ hỏng: vai trò lạ
        } else {
            state.setValue(UiState.success(user));
        }
    }

    private void onError(Exception e) {
        state.setValue(UiState.error(AuthErrors.messageFor(e)));
    }

    private boolean isLoading() {
        UiState<User> s = state.getValue();
        return s != null && s.status == UiState.Status.LOADING;
    }
}
