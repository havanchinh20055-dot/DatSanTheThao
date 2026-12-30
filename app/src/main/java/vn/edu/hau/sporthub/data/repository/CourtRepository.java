package vn.edu.hau.sporthub.data.repository;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.hau.sporthub.data.SeedCourts;
import vn.edu.hau.sporthub.data.model.Court;

/**
 * Đọc/ghi sân ở collection courts.
 *
 * Danh sách dùng addSnapshotListener: Firestore gọi lại ngay với dữ liệu hiện có, rồi gọi lại
 * mỗi khi dữ liệu đổi (kể cả do máy khác sửa) – đó là "thời gian thực". Listener chạy mãi cho tới
 * khi gọi ListenerRegistration.remove(), nên ViewModel phải gỡ trong onCleared() để khỏi rò rỉ.
 *
 * Không xóa hẳn sân: xóa = đặt active = false, để các lượt đặt cũ vẫn còn tên sân.
 * Sân bị ẩn cũng có active = false nhưng kèm hiddenBy ("admin" / "system"), xem {@link Court#visibility()}.
 */
public class CourtRepository {
    private final FirebaseFirestore db;
    private final CollectionReference courts;

    public CourtRepository(FirebaseFirestore db) {
        this.db = db;
        this.courts = db.collection("courts");
    }

    /** Đọc một lần các sân đang hoạt động (nút tạo lịch sử đặt mẫu). */
    public void getActive(ResultCallback<List<Court>> cb) {
        courts.whereEqualTo("active", true).get()
                .addOnSuccessListener(snap -> cb.onSuccess(snap.toObjects(Court.class)))
                .addOnFailureListener(cb::onError);
    }

    /** Sân đang hoạt động, cho người chơi. */
    public ListenerRegistration listenActive(ResultCallback<List<Court>> cb) {
        return listenList(courts.whereEqualTo("active", true), cb);
    }

    /**
     * Mọi sân của một chủ sân, kể cả sân đang bị ẩn và sân đã xóa (nơi gọi tự lọc theo visibility()):
     * chủ sân cần thấy sân bị Admin ẩn, Admin cần thấy mọi sân để bật/tắt.
     */
    public ListenerRegistration listenByOwner(String ownerId, ResultCallback<List<Court>> cb) {
        return listenList(courts.whereEqualTo("ownerId", ownerId), cb);
    }

    /** Như listenByOwner nhưng đọc một lần (Admin cần danh sách sân trước khi ẩn/hiện hàng loạt). */
    public void getByOwner(String ownerId, ResultCallback<List<Court>> cb) {
        courts.whereEqualTo("ownerId", ownerId).get()
                .addOnSuccessListener(snap -> cb.onSuccess(snap.toObjects(Court.class)))
                .addOnFailureListener(cb::onError);
    }

    /** Một sân; tài liệu không tồn tại thì trả null. */
    public ListenerRegistration listen(String courtId, ResultCallback<Court> cb) {
        return courts.document(courtId).addSnapshotListener((doc, e) -> {
            if (e != null) {
                cb.onError(e);
            } else {
                cb.onSuccess(doc != null && doc.exists() ? doc.toObject(Court.class) : null);
            }
        });
    }

    /** Đọc một sân một lần (form sửa sân); không tồn tại thì trả null. */
    public void get(String courtId, ResultCallback<Court> cb) {
        courts.document(courtId).get()
                .addOnSuccessListener(doc -> cb.onSuccess(doc.exists() ? doc.toObject(Court.class) : null))
                .addOnFailureListener(cb::onError);
    }

    /** Id mới cho một sân, tạo ngay trên máy (không cần mạng). */
    public String newId() {
        return courts.document().getId();
    }

    /**
     * Tạo sân với id cho trước (lấy từ newId()). Gọi lại với cùng id khi thử lại sau lỗi hết giờ
     * chỉ ghi đè cùng tài liệu, không sinh sân trùng.
     */
    public void create(String id, Court court, ResultCallback<String> cb) {
        TimeoutCallback<String> once = TimeoutCallback.schedule(cb);
        courts.document(id).set(court)
                .addOnSuccessListener(v -> once.onSuccess(id))
                .addOnFailureListener(once::onError);
    }

    /**
     * Sửa thông tin sân (court.id phải có). Chỉ ghi các ô của form, KHÔNG ghi active/hiddenBy: nếu ghi đè cả
     * tài liệu, chủ sân sửa giá lúc Admin vừa ẩn sân sẽ vô tình hiện lại sân (luật bảo mật cũng chặn việc đó).
     */
    public void update(Court court, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        Map<String, Object> m = new HashMap<>();
        m.put("name", court.name);
        m.put("sport", court.sport);
        m.put("address", court.address);
        m.put("pricePerHour", court.pricePerHour);
        m.put("openMinute", court.openMinute);
        m.put("closeMinute", court.closeMinute);
        m.put("imageUrl", court.imageUrl);
        courts.document(court.id).update(m)
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    /** Xóa mềm: active = false và bỏ hiddenBy (sân đang bị ẩn mà chủ sân xóa thì cũng thành đã xóa). */
    public void deactivate(String courtId, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        courts.document(courtId).update("active", false, "hiddenBy", FieldValue.delete())
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    /**
     * Tạo các sân mẫu còn thiếu cho chủ sân (so theo tên, kể cả sân đã xóa mềm), trả số sân đã tạo.
     * Ghi tất cả trong một WriteBatch: hoặc đủ cả, hoặc không sân nào.
     */
    public void seed(String ownerId, ResultCallback<Integer> cb) {
        TimeoutCallback<Integer> once = TimeoutCallback.schedule(cb);
        courts.whereEqualTo("ownerId", ownerId).get()
                .addOnSuccessListener(snap -> {
                    List<String> names = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        names.add(d.getString("name"));
                    }
                    List<Court> todo = SeedCourts.missing(SeedCourts.all(ownerId), names);
                    if (todo.isEmpty()) {
                        once.onSuccess(0);
                        return;
                    }
                    WriteBatch batch = db.batch();
                    for (Court c : todo) {
                        batch.set(courts.document(), c);
                    }
                    batch.commit()
                            .addOnSuccessListener(v -> once.onSuccess(todo.size()))
                            .addOnFailureListener(once::onError);
                })
                .addOnFailureListener(once::onError);
    }

    private static ListenerRegistration listenList(Query query, ResultCallback<List<Court>> cb) {
        return query.addSnapshotListener((QuerySnapshot snap, com.google.firebase.firestore.FirebaseFirestoreException e) -> {
            if (e != null) {
                cb.onError(e);
            } else {
                cb.onSuccess(snap.toObjects(Court.class));
            }
        });
    }
}
