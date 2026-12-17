package vn.edu.hau.sporthub.data.repository;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

import vn.edu.hau.sporthub.data.model.User;

/** Đọc/ghi hồ sơ người dùng ở collection users, id tài liệu chính là uid. */
public class UserRepository {
    private final CollectionReference users;

    public UserRepository(FirebaseFirestore db) {
        this.users = db.collection("users");
    }

    /**
     * Hết 15 giây chưa có trả lời thì báo NetworkTimeoutException. Lệnh ghi vẫn nằm trong
     * hàng đợi của Firestore và sẽ được gửi khi có mạng lại (ghi lại cùng dữ liệu không hại gì).
     */
    public void create(String uid, User user, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        users.document(uid).set(user)
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    /** Sửa họ tên và số điện thoại (email, vai trò không sửa được – luật cũng chặn). */
    public void updateProfile(String uid, String fullName, String phone, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        users.document(uid).update("fullName", fullName, "phone", phone)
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
