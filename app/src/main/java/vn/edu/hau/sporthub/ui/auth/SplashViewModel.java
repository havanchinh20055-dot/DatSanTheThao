package vn.edu.hau.sporthub.ui.auth;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.AuthRepository;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.data.repository.UserRepository;
import vn.edu.hau.sporthub.ui.common.AccessRoute;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Màn chờ: xem đã đăng nhập chưa, nếu rồi thì đọc hồ sơ để biết mở khu nào (theo vai trò và trạng thái). */
public class SplashViewModel extends ViewModel {
    private final AuthRepository auth = ServiceLocator.auth();
    private final UserRepository users = ServiceLocator.users();
    private final MutableLiveData<UiState<AccessRoute.Destination>> state = new MutableLiveData<>();

    public SplashViewModel() {
        load();
    }

    public LiveData<UiState<AccessRoute.Destination>> state() {
        return state;
    }

    public void load() {
        String uid = auth.currentUid();
        if (uid == null) {
            state.setValue(UiState.success(AccessRoute.Destination.SIGNED_OUT));
            return;
        }
        state.setValue(UiState.loading());
        users.get(uid, ResultCallback.of(this::onProfile,
                e -> state.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void signOut() {
        auth.signOut();
        state.setValue(UiState.success(AccessRoute.Destination.SIGNED_OUT));
    }

    private void onProfile(@Nullable User user) {
        AccessRoute.Destination d = AccessRoute.of(user);
        state.setValue(d == AccessRoute.Destination.INVALID ? UiState.error(R.string.err_generic) : UiState.success(d));
    }
}
