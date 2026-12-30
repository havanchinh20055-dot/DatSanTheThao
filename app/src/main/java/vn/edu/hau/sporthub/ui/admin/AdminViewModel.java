package vn.edu.hau.sporthub.ui.admin;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.sporthub.data.model.ActivityLog;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.ui.owner.OwnerStats;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Dữ liệu chung của 4 tab Admin, gắn với AdminActivity nên các tab dùng chung một bộ listener:
 * - users: toàn bộ người dùng (tab Duyệt, Người dùng, số "Người dùng", "Chờ duyệt", badge trên tab);
 * - sân đang hiện; lượt đặt 7 ngày gần nhất; 5 hoạt động mới nhất.
 * Cả 4 đều là listener REALTIME: chủ sân vừa đăng ký trên máy khác thì số "Chờ duyệt" tăng ngay.
 * Mọi listener được gỡ trong onCleared.
 */
public class AdminViewModel extends ViewModel {
    static final int RECENT_ACTIVITIES = 5;

    private final MutableLiveData<UiState<List<User>>> users = new MutableLiveData<>();
    private final MutableLiveData<Integer> visibleCourts = new MutableLiveData<>();
    private final MutableLiveData<List<Booking>> bookings = new MutableLiveData<>();
    private final MutableLiveData<UiState<List<ActivityLog>>> activities = new MutableLiveData<>();
    private final MediatorLiveData<AdminOverview> overview = new MediatorLiveData<>();
    /** Chip đang chọn ở tab Duyệt chủ sân (bấm thẻ "Chủ sân chờ duyệt" ở Tổng quan thì đặt về PENDING). */
    private final MutableLiveData<OwnerStatus> approvalFilter = new MutableLiveData<>(OwnerStatus.PENDING);
    /** Ô tìm kiếm và chip của tab Người dùng, giữ khi chuyển tab. */
    private String userQuery = "";
    private UserFilter.Kind userKind = UserFilter.Kind.ALL;

    private final List<ListenerRegistration> registrations = new ArrayList<>();

    public AdminViewModel() {
        overview.addSource(users, v -> recompute());
        overview.addSource(visibleCourts, v -> recompute());
        overview.addSource(bookings, v -> recompute());
        start();
    }

    public LiveData<UiState<List<User>>> users() {
        return users;
    }

    public LiveData<AdminOverview> overview() {
        return overview;
    }

    public LiveData<UiState<List<ActivityLog>>> activities() {
        return activities;
    }

    public LiveData<OwnerStatus> approvalFilter() {
        return approvalFilter;
    }

    public void setApprovalFilter(OwnerStatus status) {
        approvalFilter.setValue(status);
    }

    public String userQuery() {
        return userQuery;
    }

    public UserFilter.Kind userKind() {
        return userKind;
    }

    public void setUserFilter(String query, UserFilter.Kind kind) {
        userQuery = query == null ? "" : query;
        userKind = kind;
    }

    /** Danh sách người dùng hiện có (rỗng nếu chưa tải). */
    public List<User> currentUsers() {
        UiState<List<User>> s = users.getValue();
        return s != null && s.data != null ? s.data : new ArrayList<>();
    }

    public void retry() {
        start();
    }

    /** Quay lại tab: "hôm nay" có thể đã sang ngày mới. */
    public void refresh() {
        recompute();
    }

    private void start() {
        stop();
        users.setValue(UiState.loading());
        activities.setValue(UiState.loading());
        registrations.add(ServiceLocator.users().listenAll(ResultCallback.of(
                list -> users.setValue(UiState.success(list)),
                e -> users.setValue(UiState.error(AuthErrors.messageFor(e))))));
        registrations.add(ServiceLocator.courts().listenActive(ResultCallback.of(
                list -> visibleCourts.setValue(list.size()), e -> { })));
        String from = DateText.iso(LocalDate.now().minusDays(OwnerStats.DAYS - 1));
        registrations.add(ServiceLocator.bookings().listenSince(from, ResultCallback.of(
                bookings::setValue, e -> bookings.setValue(new ArrayList<>()))));
        registrations.add(ServiceLocator.activities().listenRecent(RECENT_ACTIVITIES, ResultCallback.of(
                list -> activities.setValue(UiState.success(list)),
                e -> activities.setValue(UiState.error(AuthErrors.messageFor(e))))));
    }

    private void recompute() {
        UiState<List<User>> u = users.getValue();
        if (u == null || u.data == null) {
            return;
        }
        Integer courts = visibleCourts.getValue();
        @Nullable List<Booking> b = bookings.getValue();
        overview.setValue(AdminOverview.compute(u.data, courts == null ? 0 : courts,
                b == null ? new ArrayList<>() : b, LocalDateTime.now()));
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
