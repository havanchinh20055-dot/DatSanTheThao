package vn.edu.hau.sporthub.ui.player;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.time.LocalDateTime;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.ActivityType;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.repository.BookingRepository;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.notify.Reminders;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.PendingId;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Màn xác nhận đặt sân: đọc sân một lần để hiện tóm tắt, rồi đặt bằng transaction giữ ô.
 * Id lượt đặt tạo một lần và dùng lại cho mọi lần bấm, nên bấm lại sau khi mất mạng không sinh lượt thứ hai.
 */
public class BookingConfirmViewModel extends ViewModel {
    private final MutableLiveData<UiState<Court>> court = new MutableLiveData<>();
    /** null = chưa bấm; LOADING đang đặt; SUCCESS đã đặt; ERROR kèm thông báo. Màn hình gọi consumed() sau khi xử lý. */
    private final MutableLiveData<UiState<Boolean>> result = new MutableLiveData<>();
    private final MutableLiveData<Integer> blocked = new MutableLiveData<>();
    private ListenerRegistration registration;

    private final BookingRepository bookings = ServiceLocator.bookings();
    private final PendingId pendingId = new PendingId();
    private String courtId;
    private LocalDate date;
    private int startMinute;
    private int endMinute;

    public LiveData<UiState<Court>> court() {
        return court;
    }

    /**
     * Lỗi khiến khoảng giờ này không đặt được nữa (id chuỗi), null nếu không có. Giữ cho tới khi người dùng bấm
     * OK, nên xoay màn hình vẫn còn hộp thoại.
     */
    public LiveData<Integer> blocked() {
        return blocked;
    }

    public void blockedShown() {
        blocked.setValue(null);
    }

    /** Ô vừa bị đặt, sân ngừng nhận đặt, hoặc giờ đã qua: phải quay lại lưới giờ chọn khác. */
    static boolean isBlocking(int messageRes) {
        return messageRes == R.string.err_slot_taken || messageRes == R.string.err_court_unavailable
                || messageRes == R.string.err_slot_past;
    }

    public LiveData<UiState<Boolean>> result() {
        return result;
    }

    public LocalDate date() {
        return date;
    }

    public int startMinute() {
        return startMinute;
    }

    public int endMinute() {
        return endMinute;
    }

    /** Gọi mỗi lần tạo view; chỉ đọc sân ở lần đầu. */
    public void start(String courtId, String isoDate, int start, int end) {
        if (this.courtId != null) {
            return;
        }
        this.courtId = courtId;
        this.date = DateText.parseIso(isoDate);
        this.startMinute = start;
        this.endMinute = end;
        load();
    }

    public void retry() {
        load();
    }

    /** Nghe sân realtime: chủ sân đổi giá hay ngừng sân trong lúc đang xác nhận thì màn hình cập nhật ngay. */
    private void load() {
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

    public void confirm() {
        UiState<Boolean> r = result.getValue();
        if (r != null && r.status == UiState.Status.LOADING) {
            return;
        }
        UiState<Court> cs = court.getValue();
        Court c = cs == null ? null : cs.data;
        if (c == null) {
            return;
        }
        if (!BookingRules.isBookable(date, startMinute, endMinute, c.openMinute, c.closeMinute, LocalDateTime.now())) {
            blocked.setValue(R.string.err_slot_past);
            return;
        }
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            result.setValue(UiState.error(R.string.err_generic));
            return;
        }
        result.setValue(UiState.loading());
        ServiceLocator.users().get(uid, ResultCallback.of(
                user -> book(uid, user == null || user.fullName == null ? "" : user.fullName),
                this::onError));
    }

    private void book(String uid, String userName) {
        Booking draft = new Booking();
        draft.courtId = courtId;
        draft.userId = uid;
        draft.userName = userName;
        draft.date = DateText.iso(date);
        draft.startMinute = startMinute;
        draft.endMinute = endMinute;
        // true = vừa tạo; false = lần bấm trước đã ghi xong (mất mạng lúc chờ): cả hai đều là đã đặt.
        String id = pendingId.get(bookings::newBookingId);
        bookings.book(id, draft, ResultCallback.of(created -> {
            remind(id, draft);
            if (Boolean.TRUE.equals(created)) { // false = lần bấm trước đã ghi (và đã ghi nhật ký)
                ServiceLocator.activities().log(ActivityType.BOOKING_CREATED, userName + " · " + draft.courtName);
            }
            result.setValue(UiState.success(true));
        }, this::onError));
    }

    /** Hẹn thông báo 30 phút trước giờ chơi (còn dưới 30 phút thì Reminders tự bỏ qua). */
    private void remind(String id, Booking draft) {
        UiState<Court> c = court.getValue();
        draft.id = id;
        draft.courtName = c != null && c.data != null ? c.data.name : "";
        Reminders.schedule(draft);
    }

    private void onError(Exception e) {
        int msg = AuthErrors.messageFor(e);
        if (isBlocking(msg)) {
            result.setValue(null);
            blocked.setValue(msg);
        } else {
            result.setValue(UiState.error(msg));
        }
    }

    public void consumed() {
        result.setValue(null);
    }

    /** Tổng tiền theo giá đang hiện (transaction tính lại theo giá mới nhất khi ghi). */
    public static long total(@Nullable Court c, int start, int end) {
        return c == null ? 0 : BookingRules.totalPrice(c.pricePerHour, end - start);
    }
}
