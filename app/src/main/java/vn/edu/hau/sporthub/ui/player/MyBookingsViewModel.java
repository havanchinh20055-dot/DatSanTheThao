package vn.edu.hau.sporthub.ui.player;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.notify.Reminders;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** "Lịch của tôi": lượt đặt của người chơi, realtime, chia hai tab Sắp tới / Đã qua; hủy lượt. */
public class MyBookingsViewModel extends ViewModel {
    public static final int TAB_UPCOMING = 0;
    public static final int TAB_PAST = 1;

    private final MutableLiveData<UiState<List<Booking>>> all = new MutableLiveData<>();
    private final MutableLiveData<Integer> tab = new MutableLiveData<>(TAB_UPCOMING);
    /** Danh sách của tab đang chọn, tính lại khi dữ liệu, tab hoặc giờ hiện tại đổi. */
    private final MediatorLiveData<UiState<List<BookingAdapter.Row>>> rows = new MediatorLiveData<>();
    /** Kết quả hủy, dùng một lần: id chuỗi thông báo. Màn hình gọi cancelShown() sau khi hiện. */
    private final MutableLiveData<UiState<Integer>> cancelState = new MutableLiveData<>();
    /** Số lượt của hai tab {Sắp tới, Đã qua}, để ghi lên tab; null khi chưa tải xong. */
    private final MutableLiveData<int[]> counts = new MutableLiveData<>();
    private ListenerRegistration registration;

    public MyBookingsViewModel() {
        rows.addSource(all, v -> recompute());
        rows.addSource(tab, v -> recompute());
        listen();
    }

    public LiveData<UiState<List<BookingAdapter.Row>>> rows() {
        return rows;
    }

    public LiveData<int[]> counts() {
        return counts;
    }

    public LiveData<Integer> tab() {
        return tab;
    }

    public LiveData<UiState<Integer>> cancelState() {
        return cancelState;
    }

    public void selectTab(int t) {
        if (tab.getValue() != t) {
            tab.setValue(t);
        }
    }

    public void retry() {
        listen();
    }

    /** Gọi khi màn hình hiện lại: lượt vừa hết giờ chuyển sang "Đã qua", nút Hủy ẩn khi còn dưới 1 tiếng. */
    public void refreshNow() {
        recompute();
    }

    public void cancel(Booking b) {
        UiState<Integer> s = cancelState.getValue();
        if (s != null && s.status == UiState.Status.LOADING) {
            return;
        }
        if (!BookingRules.canCancel(b, LocalDateTime.now())) {
            cancelState.setValue(UiState.error(R.string.booking_cancel_too_late));
            recompute();
            return;
        }
        cancelState.setValue(UiState.loading());
        ServiceLocator.bookings().cancel(b.id, ResultCallback.of(
                v -> {
                    Reminders.cancel(b.id);
                    cancelState.setValue(UiState.success(R.string.booking_cancelled));
                },
                e -> cancelState.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void cancelShown() {
        cancelState.setValue(null);
    }

    private void listen() {
        stop();
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            all.setValue(UiState.error(R.string.err_generic));
            return;
        }
        all.setValue(UiState.loading());
        registration = ServiceLocator.bookings().listenMine(uid, ResultCallback.of(
                list -> all.setValue(UiState.success(list)),
                e -> all.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    private void recompute() {
        UiState<List<Booking>> s = all.getValue();
        if (s == null) {
            return;
        }
        if (s.status != UiState.Status.SUCCESS) {
            rows.setValue(s.status == UiState.Status.LOADING ? UiState.loading() : UiState.error(s.messageRes));
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        BookingTabs tabs = BookingTabs.split(s.data, now);
        counts.setValue(new int[]{tabs.upcoming.size(), tabs.past.size()});
        boolean upcoming = tab.getValue() == TAB_UPCOMING;
        List<BookingAdapter.Row> list = new ArrayList<>();
        for (Booking b : upcoming ? tabs.upcoming : tabs.past) {
            list.add(new BookingAdapter.Row(b, b.display(now), upcoming && BookingRules.canCancel(b, now),
                    upcoming, today));
        }
        rows.setValue(UiState.success(list));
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
