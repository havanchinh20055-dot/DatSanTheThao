package vn.edu.hau.sporthub.data.repository;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Transaction;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vn.edu.hau.sporthub.data.SeedBookings;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Slot;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.DateText;

/**
 * Đặt sân, hủy sân và lịch đặt (collection bookings và slots).
 *
 * Chống đặt trùng (Kế hoạch mục 7.2): client Android không chạy được query bên trong transaction, nên
 * mỗi khung giờ (1 tiếng) có một tài liệu "khóa" slots/{courtId}_{date}_{minute}. Đặt sân = trong một transaction,
 * đọc mọi ô cần giữ; còn trống hết thì tạo lượt đặt và tạo các ô. Nếu hai người cùng bấm, Firestore
 * phát hiện tài liệu đã đọc bị người kia ghi trước và chạy lại hàm của người sau: lần chạy lại thấy ô đã
 * tồn tại nên báo "vừa có người đặt". Vì vậy không thể có hai lượt cùng giữ một ô.
 */
public class BookingRepository {
    private final FirebaseFirestore db;
    private final CollectionReference bookings;
    private final CollectionReference slots;
    private final CollectionReference courts;

    public BookingRepository(FirebaseFirestore db) {
        this.db = db;
        this.bookings = db.collection("bookings");
        this.slots = db.collection("slots");
        this.courts = db.collection("courts");
    }

    /**
     * Id cho một lượt đặt mới, tạo ngay trên máy. ViewModel giữ id này và dùng lại khi bấm xác nhận lần nữa
     * (ví dụ sau lỗi hết giờ chờ), nên lần thử lại không sinh lượt thứ hai.
     */
    public String newBookingId() {
        return bookings.document().getId();
    }

    /** Các phút đã có người giữ của một sân trong một ngày, cập nhật realtime (lưới giờ). */
    public ListenerRegistration listenTakenSlots(String courtId, String date, ResultCallback<Set<Integer>> cb) {
        return slots.whereEqualTo("courtId", courtId).whereEqualTo("date", date)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        cb.onError(e);
                        return;
                    }
                    Set<Integer> taken = new HashSet<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Long m = d.getLong("minute");
                        if (m != null) {
                            taken.add(m.intValue());
                        }
                    }
                    cb.onSuccess(taken);
                });
    }

    /**
     * Đặt sân bằng transaction giữ ô. draft cần courtId, userId, userName, date, startMinute, endMinute;
     * tên sân, chủ sân và tổng tiền lấy từ sân đọc trong transaction (giá mới nhất).
     *
     * @param cb true = vừa tạo; false = lượt với id này đã có từ trước (lần thử lại, hoặc lượt mẫu đã tạo)
     */
    public void book(String bookingId, Booking draft, ResultCallback<Boolean> cb) {
        TimeoutCallback<Boolean> once = TimeoutCallback.schedule(cb);
        DocumentReference courtRef = courts.document(draft.courtId);
        DocumentReference bookingRef = bookings.document(bookingId);
        List<Integer> minutes = BookingRules.slotMinutes(draft.startMinute, draft.endMinute);
        db.runTransaction((Transaction tx) -> {
            // Trong transaction, mọi lệnh đọc phải đứng trước mọi lệnh ghi.
            // Đọc lượt đặt trước: lần thử lại sau khi mất mạng mà lượt đã ghi xong thì coi như thành công,
            // kể cả khi sân vừa bị ngừng nhận đặt sau đó.
            DocumentSnapshot existing = tx.get(bookingRef);
            if (existing.exists()) {
                return false; // đã ghi ở lần trước (mất mạng lúc chờ kết quả): coi như thành công
            }
            DocumentSnapshot courtSnap = tx.get(courtRef);
            Court court = courtSnap.exists() ? courtSnap.toObject(Court.class) : null;
            if (court == null || !court.active
                    || draft.startMinute < court.openMinute || draft.endMinute > court.closeMinute) {
                throw new CourtUnavailableException();
            }
            List<DocumentReference> slotRefs = new ArrayList<>();
            for (int m : minutes) {
                DocumentReference ref = slots.document(BookingRules.slotId(draft.courtId, draft.date, m));
                if (tx.get(ref).exists()) {
                    throw new SlotTakenException();
                }
                slotRefs.add(ref);
            }
            Booking b = new Booking();
            b.courtId = draft.courtId;
            b.courtName = court.name;
            b.ownerId = court.ownerId;
            b.userId = draft.userId;
            b.userName = draft.userName;
            b.date = draft.date;
            b.startMinute = draft.startMinute;
            b.endMinute = draft.endMinute;
            b.totalPrice = BookingRules.totalPrice(court.pricePerHour, draft.endMinute - draft.startMinute);
            b.status = BookingStatus.BOOKED.name();
            b.checkedInAt = null;
            tx.set(bookingRef, b);
            for (int i = 0; i < minutes.size(); i++) {
                tx.set(slotRefs.get(i), new Slot(draft.courtId, draft.date, minutes.get(i), bookingId));
            }
            return true;
        }).addOnSuccessListener(once::onSuccess).addOnFailureListener(once::onError);
    }

    /** Hủy lượt đặt: đổi status sang CANCELLED và xóa các ô trong cùng transaction để ô trống lại ngay. */
    public void cancel(String bookingId, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        DocumentReference bookingRef = bookings.document(bookingId);
        db.runTransaction((Transaction tx) -> {
            DocumentSnapshot snap = tx.get(bookingRef);
            Booking b = snap.exists() ? snap.toObject(Booking.class) : null;
            if (b != null && BookingStatus.CANCELLED.name().equals(b.status)) {
                return null; // đã hủy rồi (máy khác, hoặc lần bấm trước sau khi mất mạng): coi như thành công
            }
            if (b == null || !BookingStatus.BOOKED.name().equals(b.status)) {
                throw new BookingNotCancellableException();
            }
            tx.update(bookingRef, "status", BookingStatus.CANCELLED.name());
            for (int m : BookingRules.slotMinutes(b.startMinute, b.endMinute)) {
                tx.delete(slots.document(BookingRules.slotId(b.courtId, b.date, m)));
            }
            return null;
        }).addOnSuccessListener(v -> once.onSuccess(null)).addOnFailureListener(once::onError);
    }

    /** Đánh dấu đã check-in (giờ check-in do máy chủ điền). Dùng khi quét QR và cho lịch sử mẫu. */
    public void markCheckedIn(String bookingId, ResultCallback<Void> cb) {
        TimeoutCallback<Void> once = TimeoutCallback.schedule(cb);
        bookings.document(bookingId)
                .update("status", BookingStatus.CHECKED_IN.name(), "checkedInAt", FieldValue.serverTimestamp())
                .addOnSuccessListener(once::onSuccess)
                .addOnFailureListener(once::onError);
    }

    /**
     * Một lượt đặt, cập nhật realtime (màn chi tiết lượt đặt): check-in hay hủy ở màn khác thì màn chi tiết
     * đổi ngay. null nếu lượt không tồn tại. Luật chỉ cho người đặt và chủ sân đọc.
     */
    public ListenerRegistration listen(String bookingId, ResultCallback<Booking> cb) {
        return bookings.document(bookingId).addSnapshotListener((snap, e) -> {
            if (e != null) {
                cb.onError(e);
            } else {
                cb.onSuccess(snap != null && snap.exists() ? snap.toObject(Booking.class) : null);
            }
        });
    }

    /** Mọi lượt đặt của một người chơi, cập nhật realtime (Lịch của tôi). Sắp xếp phía client. */
    public ListenerRegistration listenMine(String userId, ResultCallback<List<Booking>> cb) {
        return bookings.whereEqualTo("userId", userId).addSnapshotListener((snap, e) -> {
            if (e != null) {
                cb.onError(e);
            } else {
                cb.onSuccess(snap.toObjects(Booking.class));
            }
        });
    }

    /**
     * Mọi lượt đặt của người chơi, đọc một lần (màn quét check-in). Mất mạng thì Firestore trả bản trong
     * bộ đệm; không có cả bộ đệm thì báo lỗi sau tối đa 15 giây.
     */
    public void getMine(String userId, ResultCallback<List<Booking>> cb) {
        TimeoutCallback<List<Booking>> once = TimeoutCallback.schedule(cb);
        bookings.whereEqualTo("userId", userId).get()
                .addOnSuccessListener(snap -> once.onSuccess(snap.toObjects(Booking.class)))
                .addOnFailureListener(once::onError);
    }

    /**
     * Mọi lượt đặt ở các sân của một chủ sân, realtime (Thống kê). Lọc 7 ngày phía client để khỏi cần
     * composite index (spec mục 6); với quy mô đồ án thì chấp nhận được.
     */
    public ListenerRegistration listenOwner(String ownerId, ResultCallback<List<Booking>> cb) {
        return bookings.whereEqualTo("ownerId", ownerId).addSnapshotListener((snap, e) -> {
            if (e != null) {
                cb.onError(e);
            } else {
                cb.onSuccess(snap.toObjects(Booking.class));
            }
        });
    }

    /**
     * Mọi lượt đặt từ ngày fromDate ("yyyy-MM-dd") trở đi, ở mọi sân, realtime (Tổng quan của Admin: lượt đặt
     * hôm nay, doanh thu 7 ngày). Chuỗi ngày ISO so sánh theo thứ tự chữ cũng đúng thứ tự ngày; một điều kiện
     * khoảng trên một trường nên không cần composite index. Luật chỉ cho Admin đọc lượt của người khác.
     */
    public ListenerRegistration listenSince(String fromDate, ResultCallback<List<Booking>> cb) {
        return bookings.whereGreaterThanOrEqualTo("date", fromDate).addSnapshotListener((snap, e) -> {
            if (e != null) {
                cb.onError(e);
            } else {
                cb.onSuccess(snap.toObjects(Booking.class));
            }
        });
    }

    /**
     * Lượt đặt của người chơi trong vài ngày cho trước, đọc một lần (màn quét check-in chỉ cần hôm nay và
     * ngày mai, không cần cả lịch sử). Mất mạng thì Firestore trả bản trong bộ đệm.
     */
    public void getMineOn(String userId, List<String> dates, ResultCallback<List<Booking>> cb) {
        TimeoutCallback<List<Booking>> once = TimeoutCallback.schedule(cb);
        bookings.whereEqualTo("userId", userId).whereIn("date", dates).get()
                .addOnSuccessListener(snap -> once.onSuccess(snap.toObjects(Booking.class)))
                .addOnFailureListener(once::onError);
    }

    /**
     * Lượt đặt của mọi sân của một chủ sân trong một ngày, realtime (Lịch hôm nay). Hai điều kiện "bằng"
     * nên không cần composite index; luật chỉ cho đọc lượt có ownerId là chính mình.
     */
    public ListenerRegistration listenOwnerDay(String ownerId, String date, ResultCallback<List<Booking>> cb) {
        return bookings.whereEqualTo("ownerId", ownerId).whereEqualTo("date", date)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        cb.onError(e);
                    } else {
                        cb.onSuccess(snap.toObjects(Booking.class));
                    }
                });
    }

    /**
     * Tạo lịch sử đặt mẫu cho chính người chơi (nút debug). Chạy lần lượt từng lượt, đi qua đúng transaction
     * giữ ô như đặt thật. Id mỗi lượt cố định nên bấm lại thì lượt đã có được bỏ qua. Trả số lượt mới tạo.
     */
    public void seedHistory(List<Court> courtList, String userId, String userName, LocalDate today,
                            ResultCallback<Integer> cb) {
        List<SeedBookings.Item> plan = SeedBookings.plan(courtList, today);
        new SeedRun(plan, userId, userName, cb).next(0, 0);
    }

    /** Chạy kế hoạch lịch sử mẫu tuần tự: xong lượt này mới sang lượt sau. */
    private final class SeedRun {
        private final List<SeedBookings.Item> plan;
        private final String userId;
        private final String userName;
        private final ResultCallback<Integer> cb;

        SeedRun(List<SeedBookings.Item> plan, String userId, String userName, ResultCallback<Integer> cb) {
            this.plan = plan;
            this.userId = userId;
            this.userName = userName;
            this.cb = cb;
        }

        void next(int index, int created) {
            if (index >= plan.size()) {
                cb.onSuccess(created);
                return;
            }
            SeedBookings.Item it = plan.get(index);
            String id = SeedBookings.bookingId(userId, it);
            Booking draft = new Booking();
            draft.courtId = it.court.id;
            draft.userId = userId;
            draft.userName = userName;
            draft.date = DateText.iso(it.date);
            draft.startMinute = it.start;
            draft.endMinute = it.end;
            book(id, draft, ResultCallback.of(isNew -> {
                if (!isNew) {
                    next(index + 1, created);
                } else if (it.outcome == SeedBookings.Outcome.CHECKED_IN) {
                    markCheckedIn(id, ResultCallback.of(v -> next(index + 1, created + 1), cb::onError));
                } else if (it.outcome == SeedBookings.Outcome.CANCELLED) {
                    cancel(id, ResultCallback.of(v -> next(index + 1, created + 1), cb::onError));
                } else {
                    next(index + 1, created + 1); // NO_SHOW: giữ BOOKED, quá giờ sẽ hiện "Không đến"
                }
            }, e -> {
                if (SlotTakenException.isIn(e)) {
                    next(index + 1, created); // ô đã có người khác giữ: bỏ qua lượt này
                } else {
                    cb.onError(e);
                }
            }));
        }
    }
}
