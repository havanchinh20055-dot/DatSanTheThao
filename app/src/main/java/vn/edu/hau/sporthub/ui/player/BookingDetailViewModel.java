package vn.edu.hau.sporthub.ui.player;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDateTime;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.notify.Reminders;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Chi tiết một lượt đặt (bấm vào thẻ ở Lịch của tôi): ngày giờ, sân, địa chỉ, tổng tiền và mã check-in.
 * Lượt đặt được nghe realtime nên check-in xong (ở màn quét) hay hủy thì màn này đổi ngay. Địa chỉ không
 * lưu trong lượt đặt nên đọc thêm sân một lần. SUCCESS với data null = lượt không còn (hoặc không phải của mình).
 */
public class BookingDetailViewModel extends ViewModel {
    private final MutableLiveData<UiState<Booking>> booking = new MutableLiveData<>(UiState.loading());
    /** Sân của lượt đặt (địa chỉ, môn); null khi chưa đọc xong hoặc sân đã bị xóa hẳn. */
    private final MutableLiveData<Court> court = new MutableLiveData<>();
    /** Kết quả hủy, dùng một lần: id chuỗi thông báo. Màn hình gọi cancelShown() sau khi hiện. */
    private final MutableLiveData<UiState<Integer>> cancelState = new MutableLiveData<>();
    private ListenerRegistration registration;
    private String bookingId;
    private boolean courtRequested;

    public LiveData<UiState<Booking>> booking() {
        return booking;
    }

    public LiveData<Court> court() {
        return court;
    }

    public LiveData<UiState<Integer>> cancelState() {
        return cancelState;
    }

    /** Gọi mỗi lần tạo view; chỉ bắt đầu nghe ở lần đầu (xoay màn hình không nghe lại). */
    public void start(String id) {
        if (bookingId != null) {
            return;
        }
        bookingId = id;
        listen();
    }

    public void retry() {
        listen();
    }

    /** Gọi khi màn hình hiện lại: nút Hủy ẩn khi còn dưới 1 tiếng, lượt hết giờ chuyển sang "Không đến". */
    public void refreshNow() {
        UiState<Booking> s = booking.getValue();
        if (s != null && s.status == UiState.Status.SUCCESS) {
            booking.setValue(UiState.success(s.data));
        }
    }

    public void cancel() {
        UiState<Booking> s = booking.getValue();
        UiState<Integer> c = cancelState.getValue();
        if (s == null || s.data == null || (c != null && c.status == UiState.Status.LOADING)) {
            return;
        }
        Booking b = s.data;
        if (!BookingRules.canCancel(b, LocalDateTime.now())) {
            cancelState.setValue(UiState.error(R.string.booking_cancel_too_late));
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
        booking.setValue(UiState.loading());
        registration = ServiceLocator.bookings().listen(bookingId, ResultCallback.of(b -> {
            booking.setValue(UiState.success(b));
            loadCourt(b);
        }, e -> booking.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    private void loadCourt(@Nullable Booking b) {
        if (b == null || b.courtId == null || courtRequested) {
            return;
        }
        courtRequested = true;
        ServiceLocator.courts().get(b.courtId, ResultCallback.of(court::setValue, e -> courtRequested = false));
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
