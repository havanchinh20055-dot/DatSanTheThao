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

    public void create(String uid, User user, ResultCallback<Void> cb) {
        users.document(uid).set(user)
                .addOnSuccessListener(cb::onSuccess)
                .addOnFailureListener(cb::onError);
    }

    /** Tài liệu chưa có (đăng ký dở) thì trả null. */
    public void get(String uid, ResultCallback<User> cb) {
        users.document(uid).get()
                .addOnSuccessListener(doc -> cb.onSuccess(doc.exists() ? doc.toObject(User.class) : null))
                .addOnFailureListener(cb::onError);
    }
}
