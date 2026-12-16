package vn.edu.hau.sporthub.ui.player;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Chi tiết một sân và lưới giờ của ngày đang chọn, cả hai theo dõi realtime: chủ sân sửa giá hay xóa sân,
 * hoặc người khác vừa đặt một khung giờ, thì màn hình đổi ngay.
 * Trạng thái sân: SUCCESS với data null nghĩa là sân không còn (đã xóa mềm hoặc không tồn tại).
 */
public class CourtDetailViewModel extends ViewModel {
    /** Khoảng giờ đang chọn, cho thanh "Tiếp tục" ở dưới. */
    public static final class Selection {
        public final int start;
        public final int end;
        public final long total;
        public final boolean canContinue;

        Selection(int start, int end, long total, boolean canContinue) {
            this.start = start;
            this.end = end;
            this.total = total;
            this.canContinue = canContinue;
        }
    }

    private final MutableLiveData<UiState<Court>> court = new MutableLiveData<>();
    private final MutableLiveData<List<LocalDate>> days = new MutableLiveData<>();
    private final MutableLiveData<Integer> dayIndex = new MutableLiveData<>(0);
    private final MutableLiveData<UiState<List<SlotAdapter.Cell>>> grid = new MutableLiveData<>(UiState.loading());
    private final MutableLiveData<Selection> selection = new MutableLiveData<>();
    /** Thông báo dùng một lần (Snackbar); 0 = không có. Màn hình gọi messageShown() sau khi hiện. */
    private final MutableLiveData<Integer> message = new MutableLiveData<>(0);

    private final SlotPlanner planner = new SlotPlanner();
    private ListenerRegistration registration;
    private ListenerRegistration slotRegistration;
    private String courtId;
    private LocalDate today;
    @Nullable
    private Court current;
    /** Các phút đã có người giữ của ngày đang chọn; null = đang tải. */
    @Nullable
    private Set<Integer> taken;
    private boolean slotsFailed;
    /**
     * Khoảng giờ vừa đưa sang màn xác nhận. Khi chính người này đặt thành công, các ô đó thành "đã đặt"
     * và lựa chọn bị bỏ: đó không phải "người khác vừa đặt", nên không báo. Chọn lại ô hay đổi ngày thì xóa.
     */
    private int handedStart = -1;
    private int handedEnd = -1;

    public LiveData<UiState<Court>> court() {
        return court;
    }

    public LiveData<List<LocalDate>> days() {
        return days;
    }

    public LiveData<Integer> dayIndex() {
        return dayIndex;
    }

    public LiveData<UiState<List<SlotAdapter.Cell>>> grid() {
        return grid;
    }

    /** null khi chưa chọn ô nào. */
    public LiveData<Selection> selection() {
        return selection;
    }

    public LiveData<Integer> message() {
        return message;
    }

    public LocalDate today() {
        return today;
    }

    public LocalDate selectedDay() {
        return days.getValue().get(dayIndex.getValue());
    }

    public String courtId() {
        return courtId;
    }

    /** Gọi mỗi lần tạo view; chỉ bắt đầu nghe ở lần đầu (xoay màn hình không nghe lại). */
    public void start(String id) {
        if (courtId != null) {
            return;
        }
        courtId = id;
        resetDays();
        listen();
        listenSlots();
    }

    public void retry() {
        listen();
        listenSlots();
    }

    public void retrySlots() {
        listenSlots();
    }

    public void selectDay(int index) {
        if (index == dayIndex.getValue()) {
            return;
        }
        dayIndex.setValue(index);
        listenSlots();
    }

    /** Gọi khi màn hình hiện lại: ô vừa qua giờ chuyển xám; qua nửa đêm thì thanh ngày dời sang ngày mới. */
    public void refreshNow() {
        if (today != null && !today.equals(LocalDate.now())) {
            resetDays();
            listenSlots();
            return;
        }
        recompute();
    }

    public void toggle(int minute) {
        clearHandedOff();
        if (planner.toggle(minute) == SlotPlanner.Pick.NOT_CONTIGUOUS) {
            message.setValue(R.string.slot_not_contiguous);
        }
        publish();
    }

    /** Người chơi bấm "Tiếp tục": nhớ khoảng giờ đã chuyển sang màn xác nhận (xem handedStart). */
    public void handOff() {
        handedStart = planner.start();
        handedEnd = planner.end();
    }

    public void messageShown() {
        message.setValue(0);
    }

    private void resetDays() {
        today = LocalDate.now();
        days.setValue(BookingRules.bookableDays(today));
        dayIndex.setValue(0);
    }

    private void listen() {
        stop();
        court.setValue(UiState.loading());
        registration = ServiceLocator.courts().listen(courtId, ResultCallback.of(c -> {
            current = c != null && c.active ? c : null;
            court.setValue(UiState.success(current));
            recompute();
        }, e -> court.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    private void listenSlots() {
        stopSlots();
        clearHandedOff();
        taken = null;
        slotsFailed = false;
        recompute();
        slotRegistration = ServiceLocator.bookings().listenTakenSlots(courtId, DateText.iso(selectedDay()),
                ResultCallback.of(set -> {
                    taken = set;
                    recompute();
                }, e -> {
                    slotsFailed = true;
                    recompute();
                }));
    }

    /** Tính lại lưới mỗi khi sân, ngày, các ô đã giữ hoặc giờ hiện tại đổi. */
    private void recompute() {
        if (slotsFailed) {
            grid.setValue(UiState.error(R.string.slot_error));
            selection.setValue(null);
            return;
        }
        if (current == null || taken == null) {
            grid.setValue(UiState.loading());
            selection.setValue(null);
            return;
        }
        int oldStart = planner.start();
        int oldEnd = planner.end();
        boolean lost = planner.load(selectedDay(), current.openMinute, current.closeMinute, taken,
                LocalDateTime.now());
        if (lost) {
            boolean mine = oldStart == handedStart && oldEnd == handedEnd;
            clearHandedOff();
            if (!mine) {
                message.setValue(R.string.slot_selection_lost);
            }
        }
        publish();
    }

    private void publish() {
        if (current == null || taken == null) {
            return;
        }
        List<SlotAdapter.Cell> cells = new ArrayList<>();
        for (int m : planner.minutes()) {
            cells.add(new SlotAdapter.Cell(m, planner.state(m)));
        }
        grid.setValue(UiState.success(cells));
        if (planner.start() < 0) {
            selection.setValue(null);
        } else {
            selection.setValue(new Selection(planner.start(), planner.end(),
                    BookingRules.totalPrice(current.pricePerHour, planner.selectedMinutes()), planner.canContinue()));
        }
    }

    private void clearHandedOff() {
        handedStart = -1;
        handedEnd = -1;
    }

    private void stop() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    private void stopSlots() {
        if (slotRegistration != null) {
            slotRegistration.remove();
            slotRegistration = null;
        }
    }

    @Override
    protected void onCleared() {
        stop();
        stopSlots();
    }
}
