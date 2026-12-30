package vn.edu.hau.sporthub.ui.auth;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.ActivityType;
import vn.edu.hau.sporthub.data.model.OwnerProfile;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.AuthRepository;
import vn.edu.hau.sporthub.data.repository.NetworkTimeoutException;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.data.repository.UserRepository;
import vn.edu.hau.sporthub.ui.common.AccessRoute;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;
import vn.edu.hau.sporthub.util.TextNormalizer;

/**
 * Đăng ký gồm hai bước trên hai dịch vụ: tạo tài khoản (Authentication) rồi ghi hồ sơ (Firestore).
 * Nếu bước 2 lỗi thì xóa tài khoản vừa tạo, để người dùng đăng ký lại bằng chính email đó.
 * Chủ sân gửi kèm thông tin cụm sân và vào trạng thái chờ duyệt (PENDING): chưa dùng được giao diện
 * chủ sân cho tới khi Admin duyệt. SUCCESS mang đích cần mở.
 */
public class RegisterViewModel extends ViewModel {
    private final AuthRepository auth = ServiceLocator.auth();
    private final UserRepository users = ServiceLocator.users();

    private final MutableLiveData<Map<AccountForms.Field, Integer>> fieldErrors =
            new MutableLiveData<>(Collections.emptyMap());
    private final MutableLiveData<UiState<AccessRoute.Destination>> state = new MutableLiveData<>();

    /** Thông tin cụm sân nhập trên form (chỉ dùng khi chọn Chủ sân). */
    public static final class Venue {
        final String name;
        final String address;
        final String phone;

        public Venue(String name, String address, String phone) {
            this.name = name;
            this.address = address;
            this.phone = phone;
        }

        OwnerProfile toProfile() {
            return new OwnerProfile(name.trim(), address.trim(), TextNormalizer.normalizePhone(phone));
        }
    }

    public LiveData<Map<AccountForms.Field, Integer>> fieldErrors() {
        return fieldErrors;
    }

    public LiveData<UiState<AccessRoute.Destination>> state() {
        return state;
    }

    public void register(String name, String email, String phone, String password, String confirm, Role role,
                         Venue venue) {
        if (isLoading()) {
            return;
        }
        Map<AccountForms.Field, Integer> errors =
                AccountForms.validateRegister(name, email, phone, password, confirm, role);
        if (role == Role.OWNER) {
            AccountForms.validateVenue(errors, venue.name, venue.address, venue.phone);
        }
        fieldErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        String cleanEmail = TextNormalizer.normalizeEmail(email);
        User user = new User(name.trim(), cleanEmail, TextNormalizer.normalizePhone(phone), role);
        OwnerProfile profile = role == Role.OWNER ? venue.toProfile() : null;
        state.setValue(UiState.loading());
        auth.register(cleanEmail, password, ResultCallback.of(
                uid -> users.create(uid, user, profile, ResultCallback.of(
                        v -> done(user, profile),
                        this::rollBack)),
                e -> state.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    /** Tài khoản đã đăng nhập nhưng chưa có hồ sơ: chỉ ghi hồ sơ, email lấy từ tài khoản. */
    public void completeProfile(String name, String phone, Role role, Venue venue) {
        if (isLoading()) {
            return;
        }
        Map<AccountForms.Field, Integer> errors = AccountForms.validateProfile(name, phone, role);
        if (role == Role.OWNER) {
            AccountForms.validateVenue(errors, venue.name, venue.address, venue.phone);
        }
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
        OwnerProfile profile = role == Role.OWNER ? venue.toProfile() : null;
        state.setValue(UiState.loading());
        // Đọc trước: lần bấm trước có thể đã ghi xong (lệnh ghi lúc mất mạng được gửi khi có mạng lại).
        // Ghi đè lên hồ sơ đã có sẽ bị luật bảo mật chặn, nên khi đã có hồ sơ thì vào app luôn.
        users.get(uid, ResultCallback.of(existing -> {
            if (existing != null && existing.roleEnum() != null) {
                state.setValue(UiState.success(AccessRoute.of(existing)));
                return;
            }
            users.create(uid, user, profile, ResultCallback.of(
                    v -> done(user, profile),
                    e -> state.setValue(UiState.error(AuthErrors.messageFor(e)))));
        }, e -> state.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    /** Ghi một dòng "Hoạt động gần đây" cho Admin rồi mở đúng màn (chủ sân: màn chờ duyệt). */
    private void done(User user, @Nullable OwnerProfile profile) {
        if (profile != null) {
            ServiceLocator.activities().log(ActivityType.OWNER_SUBMITTED, user.fullName + " · " + profile.venueName);
            state.setValue(UiState.success(AccessRoute.Destination.OWNER_PENDING));
        } else {
            ServiceLocator.activities().log(ActivityType.PLAYER_REGISTERED, user.fullName);
            state.setValue(UiState.success(AccessRoute.Destination.PLAYER));
        }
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
        UiState<AccessRoute.Destination> s = state.getValue();
        return s != null && s.status == UiState.Status.LOADING;
    }
}
