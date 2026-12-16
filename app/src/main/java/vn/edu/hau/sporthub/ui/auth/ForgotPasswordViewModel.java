package vn.edu.hau.sporthub.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseAuthInvalidUserException;

import vn.edu.hau.sporthub.data.repository.AuthRepository;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;
import vn.edu.hau.sporthub.util.TextNormalizer;

/** Gửi thư đặt lại mật khẩu. SUCCESS được giữ lại để màn "đã gửi" còn nguyên khi xoay. */
public class ForgotPasswordViewModel extends ViewModel {
    private final AuthRepository auth = ServiceLocator.auth();

    /** 0 = không lỗi. */
    private final MutableLiveData<Integer> emailError = new MutableLiveData<>(0);
    private final MutableLiveData<UiState<Void>> state = new MutableLiveData<>();

    public LiveData<Integer> emailError() {
        return emailError;
    }

    public LiveData<UiState<Void>> state() {
        return state;
    }

    public void send(String email) {
        UiState<Void> s = state.getValue();
        if (s != null && s.status != UiState.Status.ERROR) {
            return; // đang gửi hoặc đã gửi
        }
        int error = AccountForms.validateEmail(email);
        emailError.setValue(error);
        if (error != 0) {
            return;
        }
        state.setValue(UiState.loading());
        auth.sendPasswordReset(TextNormalizer.normalizeEmail(email), ResultCallback.of(
                v -> state.setValue(UiState.success(null)),
                e -> {
                    // Email chưa có tài khoản vẫn báo "đã gửi", để người khác không dò được email nào đã đăng ký.
                    if (e instanceof FirebaseAuthInvalidUserException) {
                        state.setValue(UiState.success(null));
                    } else {
                        state.setValue(UiState.error(AuthErrors.messageFor(e)));
                    }
                }));
    }

    /** Sau khi đã hiện lỗi: về trạng thái chờ để bấm gửi lại. */
    public void errorShown() {
        state.setValue(null);
    }
}
