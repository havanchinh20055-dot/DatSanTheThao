package vn.edu.hau.sporthub.data.repository;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.hau.sporthub.data.model.ActivityLog;
import vn.edu.hau.sporthub.data.model.ActivityType;

/**
 * Collection activities: nhật ký sự kiện cho mục "Hoạt động gần đây" của Admin.
 * Ghi kiểu "bắn rồi quên": không chờ kết quả, lỗi thì bỏ qua, vì nhật ký không được làm hỏng thao tác chính
 * (đặt sân, đăng ký...). Luật chỉ cho ghi sự kiện mang userId của chính mình, và chỉ Admin đọc.
 */
public class ActivityRepository {
    private final CollectionReference activities;
    private final AuthRepository auth;

    public ActivityRepository(FirebaseFirestore db, AuthRepository auth) {
        this.activities = db.collection("activities");
        this.auth = auth;
    }

    public void log(ActivityType type, String message) {
        String uid = auth.currentUid();
        if (uid != null) {
            activities.document().set(data(type, message, uid));
        }
    }

    /** Tài liệu mới cho một sự kiện, để Admin ghi chung trong WriteBatch với thao tác duyệt / khoá. */
    DocumentReference newDoc() {
        return activities.document();
    }

    static Map<String, Object> data(ActivityType type, String message, String uid) {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type.name());
        m.put("message", message.length() > 200 ? message.substring(0, 200) : message);
        m.put("userId", uid);
        m.put("createdAt", FieldValue.serverTimestamp());
        return m;
    }

    /** limit sự kiện mới nhất, realtime. Sắp theo một trường nên không cần composite index. */
    public ListenerRegistration listenRecent(int limit, ResultCallback<List<ActivityLog>> cb) {
        return activities.orderBy("createdAt", Query.Direction.DESCENDING).limit(limit)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        cb.onError(e);
                    } else {
                        cb.onSuccess(snap.toObjects(ActivityLog.class));
                    }
                });
    }
}
