package vn.edu.hau.sporthub.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.ActivityType;
import vn.edu.hau.sporthub.data.model.OwnerProfile;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;
import vn.edu.hau.sporthub.util.TextNormalizer;

/**
 * Màn trạng thái tài khoản: chỉ có một thao tác ghi là "Sửa và gửi lại" của chủ sân bị từ chối.
 * Hồ sơ hiển thị lấy từ SessionViewModel (nghe realtime), nên gửi lại xong màn tự đổi sang "Chờ duyệt".
 */
public class AccountStatusViewModel extends ViewModel {
    private final MutableLiveData<Map<AccountForms.Field, Integer>> fieldErrors =
            new MutableLiveData<>(Collections.emptyMap());
    private final MutableLiveData<UiState<Void>> sendState = new MutableLiveData<>();
    /** Đang mở form sửa (giữ qua lần xoay màn hình). */
    public boolean editing;
    /** Đã đổ thông tin cũ vào form chưa (chỉ làm một lần). */
    public boolean formFilled;

    public LiveData<Map<AccountForms.Field, Integer>> fieldErrors() {
        return fieldErrors;
    }

    public LiveData<UiState<Void>> sendState() {
        return sendState;
    }

    public void resubmit(String fullName, String venueName, String address, String phone) {
        UiState<Void> s = sendState.getValue();
        if (s != null && s.status == UiState.Status.LOADING) {
            return;
        }
        Map<AccountForms.Field, Integer> errors =
                AccountForms.validateVenue(new LinkedHashMap<>(), venueName, address, phone);
        fieldErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            sendState.setValue(UiState.error(R.string.err_generic));
            return;
        }
        OwnerProfile venue = new OwnerProfile(venueName.trim(), address.trim(), TextNormalizer.normalizePhone(phone));
        sendState.setValue(UiState.loading());
        ServiceLocator.users().resubmit(uid, venue, ResultCallback.of(v -> {
            ServiceLocator.activities().log(ActivityType.OWNER_RESUBMITTED, fullName + " · " + venue.venueName);
            editing = false;
            sendState.setValue(UiState.success(null));
        }, e -> sendState.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    public void consumed() {
        sendState.setValue(null);
    }
}
