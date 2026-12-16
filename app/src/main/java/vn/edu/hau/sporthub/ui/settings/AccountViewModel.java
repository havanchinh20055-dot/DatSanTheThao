package vn.edu.hau.sporthub.ui.settings;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.AuthRepository;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Hồ sơ của người đang đăng nhập, cho tab Tài khoản. */
public class AccountViewModel extends ViewModel {
    private final AuthRepository auth = ServiceLocator.auth();
    private final MutableLiveData<UiState<User>> profile = new MutableLiveData<>();

    public AccountViewModel() {
        load();
    }

    public LiveData<UiState<User>> profile() {
        return profile;
    }

    public void load() {
        String uid = auth.currentUid();
        if (uid == null) {
            profile.setValue(UiState.error(R.string.err_generic));
            return;
        }
        profile.setValue(UiState.loading());
        ServiceLocator.users().get(uid, ResultCallback.of(
                user -> profile.setValue(user == null ? UiState.error(R.string.err_generic) : UiState.success(user)),
                e -> profile.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void signOut() {
        auth.signOut();
    }
}
