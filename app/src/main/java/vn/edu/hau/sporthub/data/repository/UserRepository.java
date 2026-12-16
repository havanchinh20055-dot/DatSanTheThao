package vn.edu.hau.sporthub.data.repository;

import android.os.Handler;
import android.os.Looper;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

import vn.edu.hau.sporthub.data.model.User;

/** Đọc/ghi hồ sơ người dùng ở collection users, id tài liệu chính là uid. */
public class UserRepository {
    /** Lệnh ghi khi mất mạng không tự báo lỗi, nên chỉ chờ tối đa chừng này. */
    private static final long WRITE_TIMEOUT_MS = 15_000;

    private final CollectionReference users;
    private final Handler main = new Handler(Looper.getMainLooper());

    public UserRepository(FirebaseFirestore db) {
        this.users = db.collection("users");
    }

    /**
     * Hết 15 giây chưa có trả lời thì báo NetworkTimeoutException. Lệnh ghi vẫn nằm trong
     * hàng đợi của Firestore và sẽ được gửi khi có mạng lại (ghi lại cùng dữ liệu không hại gì).
     */
    public void create(String uid, User user, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = new TimeoutCallback<>(cb);
        main.postDelayed(once::timeOut, WRITE_TIMEOUT_MS);
        users.document(uid).set(user)
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    /** Tài liệu chưa có (đăng ký dở) thì trả null. */
    public void get(String uid, ResultCallback<User> cb) {
        users.document(uid).get()
                .addOnSuccessListener(doc -> cb.onSuccess(doc.exists() ? doc.toObject(User.class) : null))
                .addOnFailureListener(cb::onError);
    }
}
