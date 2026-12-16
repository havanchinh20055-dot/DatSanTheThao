package vn.edu.hau.sporthub.ui.auth;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.AuthRepository;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.data.repository.UserRepository;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Màn chờ: xem đã đăng nhập chưa, nếu rồi thì đọc hồ sơ để biết mở giao diện nào. */
public class SplashViewModel extends ViewModel {

    /** Nơi cần mở sau màn chờ. */
    public static final class Route {
        public enum Kind { SIGNED_OUT, NEEDS_PROFILE, HOME }

        public final Kind kind;
        /** Chỉ có khi kind = HOME. */
        @Nullable
        public final Role role;

        Route(Kind kind, @Nullable Role role) {
            this.kind = kind;
            this.role = role;
        }
    }

    private final AuthRepository auth = ServiceLocator.auth();
    private final UserRepository users = ServiceLocator.users();
    private final MutableLiveData<UiState<Route>> state = new MutableLiveData<>();

    public SplashViewModel() {
        load();
    }

    public LiveData<UiState<Route>> state() {
        return state;
    }

    public void load() {
        String uid = auth.currentUid();
        if (uid == null) {
            state.setValue(UiState.success(new Route(Route.Kind.SIGNED_OUT, null)));
            return;
        }
        state.setValue(UiState.loading());
        users.get(uid, ResultCallback.of(this::onProfile,
                e -> state.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void signOut() {
        auth.signOut();
        state.setValue(UiState.success(new Route(Route.Kind.SIGNED_OUT, null)));
    }

    private void onProfile(@Nullable User user) {
        if (user == null) {
            state.setValue(UiState.success(new Route(Route.Kind.NEEDS_PROFILE, null)));
        } else if (user.roleEnum() == null) {
            state.setValue(UiState.error(R.string.err_generic));
        } else {
            state.setValue(UiState.success(new Route(Route.Kind.HOME, user.roleEnum())));
        }
    }
}
