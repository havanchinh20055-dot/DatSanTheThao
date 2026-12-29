package vn.edu.hau.sporthub.ui.scan;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.data.repository.TimeoutCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Màn quét QR check-in: nhận chuỗi đọc được từ camera hoặc ảnh, đối chiếu với lượt đặt của người chơi
 * (CheckInResolver) và check-in nếu hợp lệ. Kết quả giữ trong LiveData nên xoay màn hình không mất.
 */
public class ScanViewModel extends ViewModel {
    /** Trạng thái đang hiện; null = đang quét. */
    public static final class Outcome {
        /** true = đang kiểm tra / đang ghi check-in. */
        public final boolean checking;
        /** Kết quả đối chiếu; null nếu lỗi (xem errorRes) hoặc đang kiểm tra. */
        @Nullable public final CheckInResolver.Kind kind;
        @Nullable public final Booking booking;
        @Nullable public final LocalDateTime opensAt;
        /** Lỗi mạng/quyền khi đọc hoặc ghi; 0 nếu không lỗi. */
        @StringRes public final int errorRes;

        private Outcome(boolean checking, CheckInResolver.Kind kind, Booking booking,
                        LocalDateTime opensAt, int errorRes) {
            this.checking = checking;
            this.kind = kind;
            this.booking = booking;
            this.opensAt = opensAt;
            this.errorRes = errorRes;
        }

        static Outcome checking() {
            return new Outcome(true, null, null, null, 0);
        }

        static Outcome of(CheckInResolver.Result r) {
            return new Outcome(false, r.kind, r.booking, r.opensAt, 0);
        }

        static Outcome error(@StringRes int res) {
            return new Outcome(false, null, null, null, res);
        }
    }

    private final MutableLiveData<Outcome> outcome = new MutableLiveData<>();
    /** Đã hỏi quyền camera một lần trong phiên này (để biết khi nào phải mở Cài đặt). */
    private boolean permissionAsked;
    private boolean permissionDenied;

    public LiveData<Outcome> outcome() {
        return outcome;
    }

    public boolean isIdle() {
        return outcome.getValue() == null;
    }

    public boolean permissionAsked() {
        return permissionAsked;
    }

    public void markPermissionAsked() {
        permissionAsked = true;
    }

    /** Người dùng đã từ chối quyền camera ít nhất một lần (khác với "đã hỏi" khi hộp thoại còn đang mở). */
    public boolean permissionDenied() {
        return permissionDenied;
    }

    public void onPermissionResult(boolean granted) {
        if (!granted) {
            permissionDenied = true;
        }
    }

    /**
     * Camera đọc liên tục nhiều khung hình cùng một mã: chỉ khung đầu tiên được xử lý, các lần gọi sau bị
     * bỏ qua cho tới khi người dùng bấm Quét lại.
     */
    public void onCode(String raw) {
        run((steps, done) -> CheckInFlow.run(raw, steps, LocalDateTime::now, done));
    }

    /** Người chơi nhập (dán) mã check-in của lượt đặt thay vì quét QR. */
    public void onManualCode(String code) {
        run((steps, done) -> CheckInFlow.runCode(code, steps, LocalDateTime::now, done));
    }

    /** Một luồng check-in: nhận các bước truy cập Firestore và hạn chót chung. */
    private interface Flow {
        void start(CheckInFlow.Steps steps, TimeoutCallback<CheckInResolver.Result> done);
    }

    private void run(Flow flow) {
        if (!isIdle()) {
            return;
        }
        String uid = ServiceLocator.auth().currentUid();
        if (uid == null) {
            outcome.setValue(Outcome.error(R.string.err_generic));
            return;
        }
        outcome.setValue(Outcome.checking());
        // Một hạn chót 15 giây cho cả luồng (đọc sân, đọc lượt, ghi check-in).
        TimeoutCallback<CheckInResolver.Result> done = TimeoutCallback.schedule(ResultCallback.of(
                r -> outcome.setValue(Outcome.of(r)),
                e -> outcome.setValue(Outcome.error(AuthErrors.messageFor(e)))));
        flow.start(new CheckInFlow.Steps() {
            @Override
            public void courtExists(String courtId, ResultCallback<Boolean> cb) {
                ServiceLocator.courts().get(courtId, ResultCallback.of(c -> cb.onSuccess(c != null), cb::onError));
            }

            @Override
            public void allMine(ResultCallback<List<Booking>> cb) {
                ServiceLocator.bookings().getMine(uid, cb);
            }

            @Override
            public void checkIn(String bookingId, ResultCallback<Void> cb) {
                ServiceLocator.bookings().markCheckedIn(bookingId, cb);
            }
        }, done);
    }

    /** Xóa kết quả để quét tiếp. */
    public void rescan() {
        outcome.setValue(null);
    }
}
