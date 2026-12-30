package vn.edu.hau.sporthub.ui.admin;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Chi tiết một người dùng cho Admin, realtime: hồ sơ, sân của chủ sân (trừ sân đã xóa) và số lượt đặt
 * của người chơi (không tính lượt hủy). Duyệt / khoá xong thì chip và công tắc tự đổi theo. Gỡ listener trong onCleared.
 */
public class UserDetailViewModel extends ViewModel {
    private final MutableLiveData<UiState<User>> user = new MutableLiveData<>();
    private final MutableLiveData<List<Court>> courts = new MutableLiveData<>();
    private final MutableLiveData<Integer> bookingCount = new MutableLiveData<>();
    private final List<ListenerRegistration> registrations = new ArrayList<>();
    private String uid;

    /** Gọi nhiều lần (xoay màn hình) chỉ nghe một lần. */
    public void start(String uid) {
        if (uid.equals(this.uid)) {
            return;
        }
        this.uid = uid;
        listen();
    }

    public void retry() {
        listen();
    }

    private void listen() {
        stop();
        user.setValue(UiState.loading());
        registrations.add(ServiceLocator.users().listen(uid, false, ResultCallback.of(
                u -> user.setValue(u == null ? UiState.error(R.string.admin_user_gone) : UiState.success(u)),
                e -> user.setValue(UiState.error(AuthErrors.messageFor(e))))));
        registrations.add(ServiceLocator.courts().listenByOwner(uid, ResultCallback.of(list -> {
            List<Court> out = new ArrayList<>();
            for (Court c : list) {
                if (c.visibility() != Court.Visibility.DELETED) {
                    out.add(c);
                }
            }
            out.sort((a, b) -> AdminUi.text(a.name).compareTo(AdminUi.text(b.name)));
            courts.setValue(out);
        }, e -> courts.setValue(new ArrayList<>()))));
        registrations.add(ServiceLocator.bookings().listenMine(uid, ResultCallback.of(list -> {
            int n = 0;
            for (Booking b : list) {
                if (!BookingStatus.CANCELLED.name().equals(b.status)) {
                    n++;
                }
            }
            bookingCount.setValue(n);
        }, e -> bookingCount.setValue(null))));
    }

    public LiveData<UiState<User>> user() {
        return user;
    }

    public LiveData<List<Court>> courts() {
        return courts;
    }

    public LiveData<Integer> bookingCount() {
        return bookingCount;
    }

    private void stop() {
        for (ListenerRegistration r : registrations) {
            r.remove();
        }
        registrations.clear();
    }

    @Override
    protected void onCleared() {
        stop();
    }
}
