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
    /** Kết quả nút debug "Tạo dữ liệu mẫu": số sân đã tạo. */
    private final MutableLiveData<UiState<Integer>> seedState = new MutableLiveData<>();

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

    public LiveData<UiState<Integer>> seedState() {
        return seedState;
    }

    /** Chỉ gọi ở bản debug, từ tab Tài khoản của chủ sân. */
    public void seedCourts() {
        String uid = auth.currentUid();
        UiState<Integer> s = seedState.getValue();
        if (uid == null || (s != null && s.status == UiState.Status.LOADING)) {
            return;
        }
        seedState.setValue(UiState.loading());
        ServiceLocator.courts().seed(uid, ResultCallback.of(
                n -> seedState.setValue(UiState.success(n)),
                e -> seedState.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void seedShown() {
        seedState.setValue(null);
    }

    public void signOut() {
        auth.signOut();
    }
}
