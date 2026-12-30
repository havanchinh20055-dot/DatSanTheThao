package vn.edu.hau.sporthub.ui.common;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Nghe REALTIME hồ sơ của người đang đăng nhập (users/{uid}). Admin vừa duyệt, từ chối hay khoá tài khoản
 * trên máy khác thì Firestore gọi lại ngay, SessionGate tính đích mới và chuyển màn, không cần tải lại app.
 *
 * Bỏ qua bản đọc từ bộ đệm trên máy (có thể là trạng thái cũ) và bỏ qua lỗi (thường do mất mạng hoặc vừa
 * đăng xuất): khi đó cứ ở màn hiện tại. Listener được gỡ trong onCleared.
 */
public class SessionViewModel extends ViewModel {
    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<AccessRoute.Destination> destination = new MutableLiveData<>();
    @Nullable
    private ListenerRegistration registration;

    public SessionViewModel() {
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            destination.setValue(AccessRoute.Destination.SIGNED_OUT);
            return;
        }
        registration = ServiceLocator.users().listen(uid, true, ResultCallback.of(u -> {
            user.setValue(u);
            destination.setValue(AccessRoute.of(u));
        }, e -> { }));
    }

    /** Hồ sơ mới nhất từ máy chủ; null nếu tài liệu không tồn tại. */
    public LiveData<User> user() {
        return user;
    }

    public LiveData<AccessRoute.Destination> destination() {
        return destination;
    }

    @Override
    protected void onCleared() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }
}
