package vn.edu.hau.sporthub.data.repository;

import androidx.annotation.Nullable;

import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import vn.edu.hau.sporthub.notify.Reminders;

/**
 * Bọc Firebase Authentication. Mỗi hàm làm đúng một việc.
 * Listener của Task Firebase mặc định chạy trên main thread, nên callback có thể cập nhật
 * LiveData bằng setValue mà không cần chuyển luồng.
 */
public class AuthRepository {
    private final FirebaseAuth auth;

    public AuthRepository(FirebaseAuth auth) {
        this.auth = auth;
    }

    /** Uid của người đang đăng nhập, null nếu chưa đăng nhập. Firebase tự nhớ phiên đăng nhập. */
    @Nullable
    public String currentUid() {
        FirebaseUser u = auth.getCurrentUser();
        return u == null ? null : u.getUid();
    }

    @Nullable
    public String currentEmail() {
        FirebaseUser u = auth.getCurrentUser();
        return u == null ? null : u.getEmail();
    }

    public void signIn(String email, String password, ResultCallback<String> cb) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> cb.onSuccess(r.getUser().getUid()))
                .addOnFailureListener(cb::onError);
    }

    /** Chỉ tạo tài khoản đăng nhập; hồ sơ users/{uid} do UserRepository ghi. */
    public void register(String email, String password, ResultCallback<String> cb) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> cb.onSuccess(r.getUser().getUid()))
                .addOnFailureListener(cb::onError);
    }

    /** Xóa tài khoản vừa tạo khi ghi hồ sơ thất bại, để người dùng đăng ký lại được bằng email đó. */
    public void deleteCurrentUser(ResultCallback<Void> cb) {
        FirebaseUser u = auth.getCurrentUser();
        if (u == null) {
            cb.onSuccess(null);
            return;
        }
        u.delete().addOnSuccessListener(cb::onSuccess).addOnFailureListener(cb::onError);
    }

    public void sendPasswordReset(String email, ResultCallback<Void> cb) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(cb::onSuccess)
                .addOnFailureListener(cb::onError);
    }

    /**
     * Đổi mật khẩu: Firebase đòi đăng nhập gần đây cho thao tác nhạy cảm, nên xác thực lại bằng mật khẩu
     * hiện tại trước, rồi mới đặt mật khẩu mới.
     */
    public void changePassword(String current, String next, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            once.onError(new IllegalStateException("not signed in"));
            return;
        }
        user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), current))
                .continueWithTask(t -> {
                    if (!t.isSuccessful()) {
                        throw t.getException() != null ? t.getException() : new IllegalStateException();
                    }
                    return user.updatePassword(next);
                })
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    public void signOut() {
        Reminders.cancelAll(); // mọi đường đăng xuất: người dùng sau trên máy này không nhận nhắc của người trước
        auth.signOut();
    }
}
