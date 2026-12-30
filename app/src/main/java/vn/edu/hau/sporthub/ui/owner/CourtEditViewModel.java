package vn.edu.hau.sporthub.ui.owner;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.ActivityType;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.data.repository.CourtRepository;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.PendingId;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Form thêm/sửa sân. Giữ giờ mở/đóng cửa (không nằm trong ô nhập nào) để còn nguyên khi xoay màn hình.
 * Các ô chữ tự giữ nội dung nhờ có id.
 */
public class CourtEditViewModel extends ViewModel {
    /** Kết quả lưu/xóa: SUCCESS mang id chuỗi thông báo ("Đã lưu sân" / "Đã xóa sân"). */
    private final MutableLiveData<UiState<Integer>> saveState = new MutableLiveData<>();
    /** Sân đang sửa (chỉ ở chế độ sửa). SUCCESS với data null = sân không còn. */
    private final MutableLiveData<UiState<Court>> original = new MutableLiveData<>();
    private final MutableLiveData<Map<CourtForm.Field, Integer>> fieldErrors =
            new MutableLiveData<>(Collections.emptyMap());
    private final MutableLiveData<int[]> hours = new MutableLiveData<>(new int[]{BookingRules.OPEN_EARLIEST, BookingRules.CLOSE_LATEST});

    private final CourtRepository repo = ServiceLocator.courts();
    @Nullable
    private String courtId;
    /** Id của sân đang thêm, giữ nguyên qua các lần bấm Lưu. */
    private final PendingId pendingId = new PendingId();
    private boolean started;
    /** Màn hình đã đổ dữ liệu sân cũ vào các ô chưa (chỉ làm một lần). */
    public boolean formFilled;

    /** courtId rỗng = thêm mới. Gọi nhiều lần (khi xoay) chỉ có tác dụng lần đầu. */
    public void start(String id) {
        if (started) {
            return;
        }
        started = true;
        courtId = id == null || id.isEmpty() ? null : id;
        if (courtId == null) {
            formFilled = true;
            return;
        }
        original.setValue(UiState.loading());
        repo.get(courtId, ResultCallback.of(c -> {
            // Sân đang bị ẩn (Admin hoặc hệ thống) vẫn sửa được thông tin; chỉ sân đã xóa là coi như không còn.
            if (c != null && c.visibility() != Court.Visibility.DELETED) {
                // Sân tạo từ trước khi có quy định tròn giờ: gợi ý giờ hợp lệ gần nhất, lưu lại là xong.
                hours.setValue(BookingRules.normalizeOpenHours(c.openMinute, c.closeMinute));
                original.setValue(UiState.success(c));
            } else {
                original.setValue(UiState.success(null));
            }
        }, e -> original.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public boolean isEditing() {
        return courtId != null;
    }

    public LiveData<UiState<Court>> original() {
        return original;
    }

    public LiveData<UiState<Integer>> saveState() {
        return saveState;
    }

    public LiveData<Map<CourtForm.Field, Integer>> fieldErrors() {
        return fieldErrors;
    }

    /** [giờ mở, giờ đóng] tính bằng phút trong ngày. */
    public LiveData<int[]> hours() {
        return hours;
    }

    public void setOpen(int minute) {
        hours.setValue(new int[]{minute, hours.getValue()[1]});
    }

    public void setClose(int minute) {
        hours.setValue(new int[]{hours.getValue()[0], minute});
    }

    public void save(String name, @Nullable Sport sport, String address, String price, String imageUrl) {
        if (isBusy()) {
            return;
        }
        int[] h = hours.getValue();
        Map<CourtForm.Field, Integer> errors = CourtForm.validate(name, sport, address, price, h[0], h[1], imageUrl);
        fieldErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            saveState.setValue(UiState.error(R.string.err_generic));
            return;
        }
        Court c = new Court();
        c.id = courtId;
        c.name = name.trim();
        c.sport = sport.key();
        c.address = address.trim();
        c.pricePerHour = CourtForm.parsePrice(price);
        c.openMinute = h[0];
        c.closeMinute = h[1];
        c.imageUrl = imageUrl == null ? "" : imageUrl.trim();
        c.ownerId = uid;
        c.active = true; // chỉ dùng khi tạo mới; sửa sân không ghi active/hiddenBy (xem CourtRepository.update)
        saveState.setValue(UiState.loading());
        if (courtId == null) {
            repo.create(pendingId.get(repo::newId), c, ResultCallback.of(id -> {
                ServiceLocator.activities().log(ActivityType.COURT_CREATED, c.name);
                saveState.setValue(UiState.success(R.string.court_saved));
            }, this::onError));
        } else {
            repo.update(c, ResultCallback.of(v -> saveState.setValue(UiState.success(R.string.court_saved)),
                    this::onError));
        }
    }

    /** Xóa mềm (active = false). */
    public void delete() {
        if (isBusy() || courtId == null) {
            return;
        }
        saveState.setValue(UiState.loading());
        repo.deactivate(courtId, ResultCallback.of(v -> saveState.setValue(UiState.success(R.string.court_deleted)),
                this::onError));
    }

    public void consumed() {
        saveState.setValue(null);
    }

    private void onError(Exception e) {
        saveState.setValue(UiState.error(AuthErrors.messageFor(e)));
    }

    private boolean isBusy() {
        UiState<Integer> s = saveState.getValue();
        return s != null && s.status == UiState.Status.LOADING;
    }
}
