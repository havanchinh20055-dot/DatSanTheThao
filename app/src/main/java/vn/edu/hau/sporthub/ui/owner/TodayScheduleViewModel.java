package vn.edu.hau.sporthub.ui.owner;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * "Lịch hôm nay" của chủ sân: mọi lượt của các sân mình trong ngày, realtime (người chơi check-in là nhãn
 * đổi ngay). Chỉ xem, không hủy hay check-in hộ. Số điện thoại người đặt đọc từ users/{uid}, mỗi người một lần.
 */
public class TodayScheduleViewModel extends ViewModel {
    /** Dữ liệu đã tính sẵn cho màn hình. */
    public static final class Screen {
        public final LocalDate date;
        public final List<TodayScheduleAdapter.Row> rows;
        public final int total;
        public final int checkedIn;

        Screen(LocalDate date, List<TodayScheduleAdapter.Row> rows, int total, int checkedIn) {
            this.date = date;
            this.rows = rows;
            this.total = total;
            this.checkedIn = checkedIn;
        }
    }

    private final MutableLiveData<UiState<Screen>> screen = new MutableLiveData<>();
    private final Map<String, String> phones = new HashMap<>();
    /** Người đã gửi yêu cầu đọc số điện thoại (kể cả đang chờ), để không đọc lại. */
    private final Set<String> asked = new HashSet<>();
    private ListenerRegistration registration;
    private LocalDate date;
    private List<Booking> latest;

    public TodayScheduleViewModel() {
        listen(LocalDate.now());
    }

    public LiveData<UiState<Screen>> screen() {
        return screen;
    }

    public void retry() {
        listen(LocalDate.now());
    }

    /** Màn hình hiện lại: qua ngày mới thì nghe lại ngày mới, không thì tính lại nhãn theo giờ hiện tại. */
    public void refreshNow() {
        LocalDate today = LocalDate.now();
        if (!today.equals(date)) {
            listen(today);
        } else {
            recompute();
        }
    }

    private void listen(LocalDate day) {
        stop();
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            screen.setValue(UiState.error(R.string.err_generic));
            return;
        }
        date = day;
        latest = null;
        screen.setValue(UiState.loading());
        registration = ServiceLocator.bookings().listenOwnerDay(uid, DateText.iso(day), ResultCallback.of(list -> {
            latest = list;
            fetchPhones(list);
            recompute();
        }, e -> screen.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    private void fetchPhones(List<Booking> list) {
        for (Booking b : list) {
            String uid = b.userId;
            if (uid == null || !asked.add(uid)) {
                continue;
            }
            ServiceLocator.users().get(uid, ResultCallback.of(u -> {
                if (u != null && u.phone != null) {
                    phones.put(uid, u.phone);
                    recompute();
                }
            }, e -> asked.remove(uid))); // lỗi: lần cập nhật sau thử lại
        }
    }

    private void recompute() {
        if (latest == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        TodaySchedule s = TodaySchedule.build(latest, now);
        List<TodayScheduleAdapter.Row> rows = new ArrayList<>();
        for (TodaySchedule.Section sec : s.sections) {
            rows.add(TodayScheduleAdapter.Row.header(sec.courtName));
            for (Booking b : sec.bookings) {
                rows.add(TodayScheduleAdapter.Row.booking(b, b.display(now), phones.get(b.userId)));
            }
        }
        screen.setValue(UiState.success(new Screen(date, rows, s.total, s.checkedIn)));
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
