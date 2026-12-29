package vn.edu.hau.sporthub.ui.scan;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.data.repository.TimeoutCallback;
import vn.edu.hau.sporthub.util.CheckInCode;
import vn.edu.hau.sporthub.util.CourtQr;

/**
 * Luồng check-in sau khi đọc được một mã: kiểm tra sân, đọc lượt đặt, chọn lượt (CheckInResolver) và ghi
 * check-in nếu hợp lệ. Cả chuỗi dùng chung một hạn chót (done): khi mất mạng, người chơi nhận báo lỗi sau
 * tối đa 15 giây tính từ lúc quét, chứ không phải 15 giây cho từng bước cộng lại. Hết giờ rồi thì không
 * ghi check-in nữa. Lớp thuần Java, các bước truy cập Firestore được truyền vào nên có unit test.
 */
final class CheckInFlow {
    /** Các bước cần mạng. */
    interface Steps {
        /** true nếu sân có trong CSDL (kể cả đã ngừng nhận đặt). */
        void courtExists(String courtId, ResultCallback<Boolean> cb);

        /** Mọi lượt của mình: lượt cần báo "chưa đến giờ" có thể ở một ngày khác (đến nhầm ngày, mã của lượt khác). */
        void allMine(ResultCallback<List<Booking>> cb);

        void checkIn(String bookingId, ResultCallback<Void> cb);
    }

    private CheckInFlow() {
    }

    static void run(String raw, Steps steps, Supplier<LocalDateTime> clock,
                    TimeoutCallback<CheckInResolver.Result> done) {
        String courtId = CourtQr.parse(raw);
        if (courtId == null) {
            done.onSuccess(CheckInResolver.resolve(null, false, null, clock.get()));
            return;
        }
        steps.courtExists(courtId, ResultCallback.of(exists -> {
            if (done.isDone()) {
                return;
            }
            if (!exists) {
                done.onSuccess(CheckInResolver.resolve(courtId, false, null, clock.get()));
                return;
            }
            steps.allMine(ResultCallback.of(mine -> {
                if (done.isDone()) {
                    return; // đã báo hết giờ: không ghi check-in sau lưng người dùng
                }
                CheckInResolver.Result r = CheckInResolver.resolve(courtId, true, mine, clock.get());
                if (r.kind != CheckInResolver.Kind.SUCCESS) {
                    done.onSuccess(r);
                    return;
                }
                steps.checkIn(r.booking.id, ResultCallback.of(v -> done.onSuccess(r), done::onError));
            }, done::onError));
        }, done::onError));
    }

    /**
     * Check-in bằng mã người chơi nhập hoặc dán: không cần đọc sân, chỉ đọc lượt của mình, tìm đúng lượt có
     * mã này (CheckInResolver.resolveByCode) rồi ghi check-in. Mã sai định dạng thì báo ngay, không cần mạng.
     */
    static void runCode(String code, Steps steps, Supplier<LocalDateTime> clock,
                        TimeoutCallback<CheckInResolver.Result> done) {
        if (CheckInCode.normalize(code) == null) {
            done.onSuccess(CheckInResolver.resolveByCode(null, Collections.emptyList(), clock.get()));
            return;
        }
        steps.allMine(ResultCallback.of(mine -> {
            if (done.isDone()) {
                return;
            }
            CheckInResolver.Result r = CheckInResolver.resolveByCode(code, mine, clock.get());
            if (r.kind != CheckInResolver.Kind.SUCCESS) {
                done.onSuccess(r);
                return;
            }
            steps.checkIn(r.booking.id, ResultCallback.of(v -> done.onSuccess(r), done::onError));
        }, done::onError));
    }
}
