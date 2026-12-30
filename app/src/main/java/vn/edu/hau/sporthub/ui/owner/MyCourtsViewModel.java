package vn.edu.hau.sporthub.ui.owner;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.ui.player.CourtFilter;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Sân của chủ sân đang đăng nhập (kể cả sân đang bị ẩn), cập nhật realtime. Listener được gỡ trong onCleared. */
public class MyCourtsViewModel extends ViewModel {
    private final MutableLiveData<UiState<List<Court>>> courts = new MutableLiveData<>();
    private ListenerRegistration registration;

    public MyCourtsViewModel() {
        start();
    }

    public LiveData<UiState<List<Court>>> courts() {
        return courts;
    }

    public void retry() {
        start();
    }

    private void start() {
        stop();
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            courts.setValue(UiState.error(R.string.err_generic));
            return;
        }
        courts.setValue(UiState.loading());
        registration = ServiceLocator.courts().listenByOwner(uid, ResultCallback.of(
                list -> courts.setValue(UiState.success(CourtFilter.apply(withoutDeleted(list), "", null))),
                e -> courts.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    /** Sân bị ẩn vẫn hiện (kèm chip trạng thái); chỉ bỏ sân chủ sân đã xóa. */
    static List<Court> withoutDeleted(List<Court> list) {
        List<Court> out = new ArrayList<>();
        for (Court c : list) {
            if (c.visibility() != Court.Visibility.DELETED) {
                out.add(c);
            }
        }
        return out;
    }

    private void stop() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    @Override
    protected void onCleared() {
        stop(); // gỡ listener khi màn hình bị đóng hẳn, tránh rò rỉ và cập nhật vào màn đã đóng
    }
}
