package vn.edu.hau.sporthub.data.repository;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.hau.sporthub.data.AdminPlan;
import vn.edu.hau.sporthub.data.model.AccountStatus;
import vn.edu.hau.sporthub.data.model.ActivityType;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;

/**
 * Ghi các thao tác của Admin. Mỗi thao tác là MỘT WriteBatch: đổi hồ sơ người dùng + ẩn/hiện các sân của
 * chủ sân + ghi một dòng nhật ký. Batch ghi nguyên khối: hoặc tất cả cùng thành công, hoặc không gì thay đổi,
 * nên không bao giờ có cảnh chủ sân đã bị khoá mà sân vẫn còn hiện.
 */
public class AdminRepository {
    private final FirebaseFirestore db;
    private final AuthRepository auth;
    private final CourtRepository courts;
    private final ActivityRepository activities;

    public AdminRepository(FirebaseFirestore db, AuthRepository auth, CourtRepository courts,
                           ActivityRepository activities) {
        this.db = db;
        this.auth = auth;
        this.courts = courts;
        this.activities = activities;
    }

    /** Lỗi khi thao tác không còn hợp lệ (ví dụ máy khác vừa duyệt xong hồ sơ này). */
    public static class NotAllowedException extends Exception {
    }

    /**
     * Duyệt / từ chối / thu hồi / khoá / mở khoá. Đọc lại hồ sơ và danh sách sân từ máy chủ ngay trước khi ghi,
     * để quyết định ẩn/hiện dựa trên trạng thái mới nhất (không dựa vào bản đang hiện trên màn hình).
     */
    public void perform(AdminPlan.Action action, String targetUid, @Nullable String reason, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        String adminUid = auth.currentUid();
        if (adminUid == null) {
            once.onError(new NotAllowedException());
            return;
        }
        db.collection("users").document(targetUid).get(Source.SERVER).addOnSuccessListener(doc -> {
            User target = doc.exists() ? doc.toObject(User.class) : null;
            if (target == null || !AdminPlan.allowed(action, target, adminUid)
                    || (AdminPlan.needsReason(action) && !AdminPlan.validReason(reason))) {
                once.onError(new NotAllowedException());
                return;
            }
            if (target.roleEnum() != Role.OWNER) {
                commit(action, target, reason, new ArrayList<>(), adminUid, once);
                return;
            }
            courts.getByOwner(targetUid, ResultCallback.of(
                    list -> commit(action, target, reason, list, adminUid, once), once::onError));
        }).addOnFailureListener(once::onError);
    }

    private void commit(AdminPlan.Action action, User target, @Nullable String reason, List<Court> ownerCourts,
                        String adminUid, TimeoutCallback<Void> once) {
        WriteBatch batch = db.batch();
        batch.update(db.collection("users").document(target.uid), userChanges(action, reason, adminUid));
        for (AdminPlan.CourtChange c : AdminPlan.courtChanges(action, target, ownerCourts)) {
            batch.update(db.collection("courts").document(c.courtId), courtFields(c));
        }
        String who = target.fullName == null ? "" : target.fullName;
        String message = target.roleEnum() == Role.OWNER && !target.venueName().isEmpty()
                ? who + " · " + target.venueName() : who;
        batch.set(activities.newDoc(), ActivityRepository.data(AdminPlan.activityType(action), message, adminUid));
        batch.commit().addOnSuccessListener(once::onSuccess).addOnFailureListener(once::onError);
    }

    private static Map<String, Object> userChanges(AdminPlan.Action action, @Nullable String reason, String adminUid) {
        Map<String, Object> m = new HashMap<>();
        switch (action) {
            case APPROVE:
                m.put("ownerStatus", OwnerStatus.APPROVED.name());
                m.put("rejectReason", FieldValue.delete());
                m.put("reviewedBy", adminUid);
                m.put("reviewedAt", FieldValue.serverTimestamp());
                break;
            case REJECT:
            case REVOKE:
                m.put("ownerStatus", OwnerStatus.REJECTED.name());
                m.put("rejectReason", reason == null ? "" : reason.trim());
                m.put("reviewedBy", adminUid);
                m.put("reviewedAt", FieldValue.serverTimestamp());
                break;
            case LOCK:
                m.put("accountStatus", AccountStatus.LOCKED.name());
                break;
            default:
                m.put("accountStatus", AccountStatus.ACTIVE.name());
                break;
        }
        return m;
    }

    private static Map<String, Object> courtFields(AdminPlan.CourtChange c) {
        Map<String, Object> m = new HashMap<>();
        m.put("active", c.active);
        m.put("hiddenBy", c.hiddenBy == null ? FieldValue.delete() : c.hiddenBy);
        return m;
    }

    /** Công tắc Hiện/Ẩn một sân trong Chi tiết người dùng. */
    public void setCourtVisible(Court court, boolean visible, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        String adminUid = auth.currentUid();
        AdminPlan.CourtChange change = AdminPlan.toggle(court, visible);
        if (adminUid == null || change == null) {
            once.onError(new NotAllowedException());
            return;
        }
        WriteBatch batch = db.batch();
        DocumentReference ref = db.collection("courts").document(court.id);
        batch.update(ref, courtFields(change));
        batch.set(activities.newDoc(), ActivityRepository.data(
                visible ? ActivityType.COURT_SHOWN : ActivityType.COURT_HIDDEN,
                court.name == null ? "" : court.name, adminUid));
        batch.commit().addOnSuccessListener(once::onSuccess).addOnFailureListener(once::onError);
    }
}
