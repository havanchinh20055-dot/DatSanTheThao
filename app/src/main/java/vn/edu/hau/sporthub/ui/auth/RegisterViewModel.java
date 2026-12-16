package vn.edu.hau.sporthub.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.AuthRepository;
import vn.edu.hau.sporthub.data.repository.NetworkTimeoutException;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.data.repository.UserRepository;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;
import vn.edu.hau.sporthub.util.TextNormalizer;

/**
 * Đăng ký gồm hai bước trên hai dịch vụ: tạo tài khoản (Authentication) rồi ghi hồ sơ (Firestore).
 * Nếu bước 2 lỗi thì xóa tài khoản vừa tạo, để người dùng đăng ký lại bằng chính email đó.
 * SUCCESS mang vai trò để mở đúng giao diện.
 */
public class RegisterViewModel extends ViewModel {
    private final AuthRepository auth = ServiceLocator.auth();
    private final UserRepository users = ServiceLocator.users();

    private final MutableLiveData<Map<AccountForms.Field, Integer>> fieldErrors =
            new MutableLiveData<>(Collections.emptyMap());
    private final MutableLiveData<UiState<Role>> state = new MutableLiveData<>();

    public LiveData<Map<AccountForms.Field, Integer>> fieldErrors() {
        return fieldErrors;
    }

    public LiveData<UiState<Role>> state() {
        return state;
    }

    public void register(String name, String email, String phone, String password, String confirm, Role role) {
        if (isLoading()) {
            return;
        }
        Map<AccountForms.Field, Integer> errors =
                AccountForms.validateRegister(name, email, phone, password, confirm, role);
        fieldErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        String cleanEmail = TextNormalizer.normalizeEmail(email);
        User user = new User(name.trim(), cleanEmail, TextNormalizer.normalizePhone(phone), role);
        state.setValue(UiState.loading());
        auth.register(cleanEmail, password, ResultCallback.of(
                uid -> users.create(uid, user, ResultCallback.of(
                        v -> state.setValue(UiState.success(role)),
                        this::rollBack)),
                e -> state.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    /** Tài khoản đã đăng nhập nhưng chưa có hồ sơ: chỉ ghi hồ sơ, email lấy từ tài khoản. */
    public void completeProfile(String name, String phone, Role role) {
        if (isLoading()) {
            return;
        }
        Map<AccountForms.Field, Integer> errors = AccountForms.validateProfile(name, phone, role);
        fieldErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        String uid = auth.currentUid();
        if (uid == null) {
            state.setValue(UiState.error(R.string.err_generic));
            return;
        }
        User user = new User(name.trim(), TextNormalizer.normalizeEmail(auth.currentEmail()),
                TextNormalizer.normalizePhone(phone), role);
        state.setValue(UiState.loading());
        // Đọc trước: lần bấm trước có thể đã ghi xong (lệnh ghi lúc mất mạng được gửi khi có mạng lại).
        // Ghi đè lên hồ sơ đã có sẽ bị luật bảo mật chặn, nên khi đã có hồ sơ thì vào app luôn.
        users.get(uid, ResultCallback.of(existing -> {
            if (existing != null && existing.roleEnum() != null) {
                state.setValue(UiState.success(existing.roleEnum()));
                return;
            }
            users.create(uid, user, ResultCallback.of(
                    v -> state.setValue(UiState.success(role)),
                    e -> state.setValue(UiState.error(AuthErrors.messageFor(e)))));
        }, e -> state.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void consumed() {
        state.setValue(null);
    }

    /** Ghi hồ sơ lỗi: xóa tài khoản vừa tạo rồi báo lỗi gốc (xóa lỗi thì lần sau vào "Hoàn tất hồ sơ"). */
    private void rollBack(Exception createError) {
        int message = AuthErrors.messageFor(createError);
        if (createError instanceof NetworkTimeoutException) {
            // Mất mạng: lệnh ghi hồ sơ vẫn chờ trong hàng đợi và sẽ được gửi khi có mạng,
            // nên giữ tài khoản (xóa lúc này cũng sẽ lỗi vì không có mạng).
            state.setValue(UiState.error(message));
            return;
        }
        auth.deleteCurrentUser(ResultCallback.of(
                v -> state.setValue(UiState.error(message)),
                e -> state.setValue(UiState.error(message))));
    }

    private boolean isLoading() {
        UiState<Role> s = state.getValue();
        return s != null && s.status == UiState.Status.LOADING;
    }
}
