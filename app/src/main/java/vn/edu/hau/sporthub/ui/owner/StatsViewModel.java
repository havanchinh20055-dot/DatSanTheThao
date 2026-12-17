package vn.edu.hau.sporthub.ui.owner;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Tab "Thống kê" của chủ sân: nghe mọi lượt đặt ở sân của mình (realtime) và gom số liệu 7 ngày. */
public class StatsViewModel extends ViewModel {
    public static final int CHART_REVENUE = 0;
    public static final int CHART_BOOKINGS = 1;

    private final MutableLiveData<UiState<List<Booking>>> all = new MutableLiveData<>();
    private final MediatorLiveData<UiState<OwnerStats>> stats = new MediatorLiveData<>();
    /** Biểu đồ đang xem: doanh thu hay lượt đặt; giữ qua xoay màn hình. */
    private final MutableLiveData<Integer> chart = new MutableLiveData<>(CHART_REVENUE);
    private ListenerRegistration registration;

    public StatsViewModel() {
        stats.addSource(all, v -> recompute());
        listen();
    }

    public LiveData<UiState<OwnerStats>> stats() {
        return stats;
    }

    public LiveData<Integer> chart() {
        return chart;
    }

    public void selectChart(int c) {
        if (chart.getValue() != c) {
            chart.setValue(c);
        }
    }

    public void retry() {
        listen();
    }

    /** Màn hình hiện lại: tính lại theo giờ hiện tại (qua ngày mới, lượt vừa kết thúc). */
    public void refreshNow() {
        recompute();
    }

    private void listen() {
        stop();
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            all.setValue(UiState.error(R.string.err_generic));
            return;
        }
        all.setValue(UiState.loading());
        registration = ServiceLocator.bookings().listenOwner(uid, ResultCallback.of(
                list -> all.setValue(UiState.success(list)),
                e -> all.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    private void recompute() {
        UiState<List<Booking>> s = all.getValue();
        if (s == null) {
            return;
        }
        if (s.status != UiState.Status.SUCCESS || s.data == null) {
            stats.setValue(s.status == UiState.Status.LOADING ? UiState.loading() : UiState.error(s.messageRes));
            return;
        }
        stats.setValue(UiState.success(OwnerStats.compute(s.data, LocalDateTime.now())));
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
