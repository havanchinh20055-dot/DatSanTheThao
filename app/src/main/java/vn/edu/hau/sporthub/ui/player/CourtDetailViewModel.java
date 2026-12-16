package vn.edu.hau.sporthub.ui.player;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Chi tiết một sân, theo dõi realtime: chủ sân sửa giá hay xóa sân thì màn hình đổi ngay.
 * SUCCESS với data null nghĩa là sân không còn (đã xóa mềm hoặc không tồn tại).
 */
public class CourtDetailViewModel extends ViewModel {
    private final MutableLiveData<UiState<Court>> court = new MutableLiveData<>();
    private ListenerRegistration registration;
    private String courtId;

    public LiveData<UiState<Court>> court() {
        return court;
    }

    /** Gọi mỗi lần tạo view; chỉ bắt đầu nghe ở lần đầu (xoay màn hình không nghe lại). */
    public void start(String id) {
        if (courtId != null) {
            return;
        }
        courtId = id;
        listen();
    }

    public void retry() {
        listen();
    }

    private void listen() {
        stop();
        court.setValue(UiState.loading());
        registration = ServiceLocator.courts().listen(courtId, ResultCallback.of(
                c -> court.setValue(UiState.success(c != null && c.active ? c : null)),
                e -> court.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    private void stop() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    @Override
    protected void onCleared() {
        stop();
    }
}
