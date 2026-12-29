package vn.edu.hau.sporthub.ui.settings;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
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
    /** Kết quả nút debug "Tạo lịch sử đặt mẫu": số lượt đã tạo. */
    private final MutableLiveData<UiState<Integer>> seedBookingsState = new MutableLiveData<>();
    /** Ba con số ở thẻ hồ sơ của người chơi; null khi chưa tải hoặc không phải người chơi. */
    private final MutableLiveData<PlayerSummary> summary = new MutableLiveData<>();
    private ListenerRegistration summaryRegistration;
    @Nullable
    private List<Booking> lastBookings;

    public AccountViewModel() {
        load();
    }

    public LiveData<UiState<User>> profile() {
        return profile;
    }

    public LiveData<PlayerSummary> summary() {
        return summary;
    }

    /**
     * Chỉ tab Tài khoản của người chơi gọi: nghe lượt đặt của mình (realtime) để đếm số lượt sắp tới, đã
     * check-in và giờ đã chơi. Gọi nhiều lần (xoay màn hình) chỉ nghe một lần.
     */
    public void startPlayerSummary() {
        String uid = auth.currentUid();
        if (summaryRegistration != null || uid == null) {
            return;
        }
        summaryRegistration = ServiceLocator.bookings().listenMine(uid, ResultCallback.of(list -> {
            lastBookings = list;
            summary.setValue(PlayerSummary.of(list, LocalDateTime.now()));
        }, e -> summary.setValue(null)));
    }

    /** Màn hình hiện lại: lượt vừa hết giờ không còn tính là "sắp tới". */
    public void refreshSummary() {
        if (lastBookings != null) {
            summary.setValue(PlayerSummary.of(lastBookings, LocalDateTime.now()));
        }
    }

    @Override
    protected void onCleared() {
        if (summaryRegistration != null) {
            summaryRegistration.remove();
            summaryRegistration = null;
        }
    }

    /** Đọc lại hồ sơ (sau khi sửa thông tin) mà không hiện vòng xoay nếu đã có dữ liệu. */
    public void refresh() {
        UiState<User> cur = profile.getValue();
        String uid = auth.currentUid();
        if (cur == null || cur.status != UiState.Status.SUCCESS || uid == null) {
            load();
            return;
        }
        ServiceLocator.users().get(uid, ResultCallback.of(
                user -> {
                    if (user != null) {
                        profile.setValue(UiState.success(user));
                    }
                }, e -> { }));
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

    public LiveData<UiState<Integer>> seedBookingsState() {
        return seedBookingsState;
    }

    /** Chỉ gọi ở bản debug, từ tab Tài khoản của người chơi: lịch sử đặt của chính mình ở các sân đang mở. */
    public void seedBookings() {
        String uid = auth.currentUid();
        UiState<Integer> s = seedBookingsState.getValue();
        if (uid == null || (s != null && s.status == UiState.Status.LOADING)) {
            return;
        }
        UiState<User> p = profile.getValue();
        String name = p != null && p.data != null && p.data.fullName != null ? p.data.fullName : "";
        seedBookingsState.setValue(UiState.loading());
        ServiceLocator.courts().getActive(ResultCallback.of(courts -> {
            if (courts.isEmpty()) {
                seedBookingsState.setValue(UiState.error(R.string.seed_bookings_no_courts));
                return;
            }
            ServiceLocator.bookings().seedHistory(courts, uid, name, LocalDate.now(), ResultCallback.of(
                    n -> seedBookingsState.setValue(UiState.success(n)),
                    e -> seedBookingsState.setValue(UiState.error(AuthErrors.messageFor(e)))));
        }, e -> seedBookingsState.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void seedBookingsShown() {
        seedBookingsState.setValue(null);
    }

    public void signOut() {
        auth.signOut(); // AuthRepository.signOut cũng hủy mọi lịch nhắc
    }
}
