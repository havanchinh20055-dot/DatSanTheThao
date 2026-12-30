package vn.edu.hau.sporthub.data.repository;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.hau.sporthub.data.model.AccountStatus;
import vn.edu.hau.sporthub.data.model.OwnerProfile;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;

/** Đọc/ghi hồ sơ người dùng ở collection users, id tài liệu chính là uid. */
public class UserRepository {
    private final CollectionReference users;

    public UserRepository(FirebaseFirestore db) {
        this.users = db.collection("users");
    }

    /**
     * Tạo hồ sơ. Ghi bằng Map gồm đúng các trường luật bảo mật cho phép: người chơi ACTIVE; chủ sân thêm
     * ownerStatus = PENDING, thông tin cụm sân và ngày gửi (chờ Admin duyệt).
     * Hết 15 giây chưa có trả lời thì báo NetworkTimeoutException. Lệnh ghi vẫn nằm trong
     * hàng đợi của Firestore và sẽ được gửi khi có mạng lại (ghi lại cùng dữ liệu không hại gì).
     */
    public void create(String uid, User user, @Nullable OwnerProfile venue, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        users.document(uid).set(createMap(user, venue))
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    static Map<String, Object> createMap(User user, @Nullable OwnerProfile venue) {
        Map<String, Object> m = new HashMap<>();
        m.put("fullName", user.fullName);
        m.put("email", user.email);
        m.put("phone", user.phone);
        m.put("role", user.role);
        m.put("createdAt", FieldValue.serverTimestamp());
        m.put("accountStatus", AccountStatus.ACTIVE.name());
        if (Role.OWNER.key().equals(user.role)) {
            m.put("ownerStatus", OwnerStatus.PENDING.name());
            m.put("ownerProfile", venueMap(venue));
            m.put("submittedAt", FieldValue.serverTimestamp());
        }
        return m;
    }

    private static Map<String, Object> venueMap(@Nullable OwnerProfile venue) {
        Map<String, Object> m = new HashMap<>();
        m.put("venueName", venue == null ? "" : venue.venueName);
        m.put("address", venue == null ? "" : venue.address);
        m.put("phone", venue == null ? "" : venue.phone);
        return m;
    }

    /** Sửa họ tên và số điện thoại (email, vai trò không sửa được – luật cũng chặn). */
    public void updateProfile(String uid, String fullName, String phone, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        users.document(uid).update("fullName", fullName, "phone", phone)
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    /**
     * Chủ sân bị từ chối sửa thông tin cụm sân và gửi lại: về PENDING, ngày gửi mới. Luật chỉ cho chuyển
     * REJECTED → PENDING, không cho tự duyệt; lý do từ chối cũ vẫn giữ để Admin xem.
     */
    public void resubmit(String uid, OwnerProfile venue, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        users.document(uid).update("ownerStatus", OwnerStatus.PENDING.name(),
                        "ownerProfile", venueMap(venue),
                        "submittedAt", FieldValue.serverTimestamp())
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    /** Tài liệu chưa có (đăng ký dở) thì trả null. */
    public void get(String uid, ResultCallback<User> cb) {
        users.document(uid).get()
                .addOnSuccessListener(doc -> cb.onSuccess(doc.exists() ? doc.toObject(User.class) : null))
                .addOnFailureListener(cb::onError);
    }

    /**
     * Nghe realtime một hồ sơ; tài liệu không tồn tại thì trả null. skipCache = true: bỏ qua bản đọc từ bộ đệm
     * trên máy (có thể cũ) và bản ghi chưa được máy chủ xác nhận, chỉ báo khi có dữ liệu từ máy chủ – dùng để
     * điều hướng theo trạng thái tài khoản.
     *
     * Phải bật MetadataChanges.INCLUDE: khi máy vừa tự ghi hồ sơ (đăng ký, gửi lại hồ sơ), bản đầu tiên đến từ
     * bộ đệm; lúc máy chủ xác nhận, dữ liệu không đổi mà chỉ đổi metadata, nên nếu không bật thì listener
     * không được gọi lại và màn trạng thái chờ mãi.
     */
    public ListenerRegistration listen(String uid, boolean skipCache, ResultCallback<User> cb) {
        MetadataChanges metadata = skipCache ? MetadataChanges.INCLUDE : MetadataChanges.EXCLUDE;
        return users.document(uid).addSnapshotListener(metadata, (doc, e) -> {
            if (e != null) {
                cb.onError(e);
            } else if (doc != null && !(skipCache
                    && (doc.getMetadata().isFromCache() || doc.getMetadata().hasPendingWrites()))) {
                cb.onSuccess(doc.exists() ? doc.toObject(User.class) : null);
            }
        });
    }

    /** Toàn bộ người dùng, realtime. Luật chỉ cho Admin truy vấn cả collection. */
    public ListenerRegistration listenAll(ResultCallback<List<User>> cb) {
        return users.addSnapshotListener((snap, e) -> {
            if (e != null) {
                cb.onError(e);
            } else {
                cb.onSuccess(snap.toObjects(User.class));
            }
        });
    }
}
