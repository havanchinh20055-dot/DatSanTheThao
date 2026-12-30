package vn.edu.hau.sporthub.ui.admin;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.AdminPlan;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.repository.AdminRepository;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Chạy một thao tác của Admin (sau khi đã xác nhận ở bottom sheet) và báo kết quả cho Snackbar.
 * SUCCESS mang id chuỗi thông báo; một lúc chỉ chạy một thao tác.
 */
public class AdminActionViewModel extends ViewModel {
    private final MutableLiveData<UiState<Integer>> state = new MutableLiveData<>();

    public LiveData<UiState<Integer>> state() {
        return state;
    }

    public boolean isBusy() {
        UiState<Integer> s = state.getValue();
        return s != null && s.status == UiState.Status.LOADING;
    }

    public void perform(AdminPlan.Action action, String uid, @Nullable String reason) {
        if (isBusy()) {
            return;
        }
        state.setValue(UiState.loading());
        ServiceLocator.admin().perform(action, uid, reason, ResultCallback.of(
                v -> state.setValue(UiState.success(doneMessage(action))), this::onError));
    }

    public void setCourtVisible(Court court, boolean visible) {
        if (isBusy()) {
            return;
        }
        state.setValue(UiState.loading());
        ServiceLocator.admin().setCourtVisible(court, visible, ResultCallback.of(
                v -> state.setValue(UiState.success(visible ? R.string.admin_done_court_shown
                        : R.string.admin_done_court_hidden)), this::onError));
    }

    private void onError(Exception e) {
        state.setValue(UiState.error(e instanceof AdminRepository.NotAllowedException
                ? R.string.admin_err_not_allowed : AuthErrors.messageFor(e)));
    }

    public void consumed() {
        state.setValue(null);
    }

    @StringRes
    static int doneMessage(AdminPlan.Action action) {
        switch (action) {
            case APPROVE:
                return R.string.admin_done_approved;
            case REJECT:
                return R.string.admin_done_rejected;
            case REVOKE:
                return R.string.admin_done_revoked;
            case LOCK:
                return R.string.admin_done_locked;
            default:
                return R.string.admin_done_unlocked;
        }
    }
}
