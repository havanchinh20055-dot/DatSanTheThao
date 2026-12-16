package vn.edu.hau.sporthub.data.repository;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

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

    public void signOut() {
        auth.signOut();
    }
}
