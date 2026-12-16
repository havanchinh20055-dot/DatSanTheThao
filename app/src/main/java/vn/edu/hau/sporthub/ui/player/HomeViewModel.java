package vn.edu.hau.sporthub.ui.player;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Trang chủ người chơi: danh sách sân đang hoạt động (realtime) đã qua bộ lọc.
 * Từ khóa và môn đang chọn nằm ở đây nên giữ nguyên khi xoay màn hình.
 */
public class HomeViewModel extends ViewModel {
    private final MutableLiveData<UiState<List<Court>>> courts = new MutableLiveData<>();
    private final MutableLiveData<String> userName = new MutableLiveData<>("");
    private ListenerRegistration registration;
    /** Toàn bộ sân nhận từ Firestore, chưa lọc. */
    private List<Court> all = Collections.emptyList();
    private String query = "";
    @Nullable
    private Sport sport;

    public HomeViewModel() {
        loadName();
        start();
    }

    /** Danh sách đã lọc. */
    public LiveData<UiState<List<Court>>> courts() {
        return courts;
    }

    /** Tên trong hồ sơ cho lời chào; rỗng khi chưa tải được. */
    public LiveData<String> userName() {
        return userName;
    }

    public String query() {
        return query;
    }

    @Nullable
    public Sport sport() {
        return sport;
    }

    /** Có sân nào trên hệ thống không (để phân biệt "chưa có sân" với "không có kết quả"). */
    public boolean hasAnyCourt() {
        return !all.isEmpty();
    }

    public void setQuery(String q) {
        String v = q == null ? "" : q;
        if (!v.equals(query)) {
            query = v;
            publish();
        }
    }

    public void setSport(@Nullable Sport s) {
        if (s != sport) {
            sport = s;
            publish();
        }
    }

    public void clearFilter() {
        query = "";
        sport = null;
        publish();
    }

    public void retry() {
        start();
    }

    private void loadName() {
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            return;
        }
        ServiceLocator.users().get(uid, ResultCallback.of(
                u -> userName.setValue(u == null || u.fullName == null ? "" : u.fullName),
                e -> { /* lời chào không có tên vẫn dùng được */ }));
    }

    private void start() {
        stop();
        courts.setValue(UiState.loading());
        registration = ServiceLocator.courts().listenActive(ResultCallback.of(
                list -> {
                    all = list;
                    emit();
                },
                e -> courts.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    /** Lọc lại từ danh sách gốc; chỉ khi đã có dữ liệu (đang loading/lỗi thì giữ nguyên trạng thái). */
    private void publish() {
        UiState<List<Court>> cur = courts.getValue();
        if (cur != null && cur.status != UiState.Status.SUCCESS) {
            return;
        }
        emit();
    }

    private void emit() {
        courts.setValue(UiState.success(CourtFilter.apply(all, query, sport)));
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
