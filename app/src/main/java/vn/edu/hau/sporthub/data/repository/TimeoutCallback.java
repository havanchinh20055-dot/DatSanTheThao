package vn.edu.hau.sporthub.data.repository;

import android.os.Handler;
import android.os.Looper;

/**
 * Bọc một callback để chỉ kết quả đến trước được dùng: kết quả thật hoặc hết giờ.
 * Cần vì lệnh ghi Firestore khi mất mạng không báo lỗi mà nằm chờ trong hàng đợi,
 * nên màn hình sẽ quay mãi nếu không có giới hạn thời gian.
 */
public class TimeoutCallback<T> implements ResultCallback<T> {
    /** Lệnh ghi khi mất mạng không tự báo lỗi, nên chỉ chờ tối đa chừng này. */
    public static final long WRITE_TIMEOUT_MS = 15_000;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final ResultCallback<T> target;
    private boolean done;

    public TimeoutCallback(ResultCallback<T> target) {
        this.target = target;
    }

    @Override
    public void onSuccess(T value) {
        if (!done) {
            done = true;
            target.onSuccess(value);
        }
    }

    @Override
    public void onError(Exception e) {
        if (!done) {
            done = true;
            target.onError(e);
        }
    }

    /** Bọc cb và hẹn giờ 15 giây trên main thread. Dùng cho mọi lệnh ghi Firestore. */
    public static <T> TimeoutCallback<T> schedule(ResultCallback<T> cb) {
        TimeoutCallback<T> once = new TimeoutCallback<>(cb);
        MAIN.postDelayed(once::timeOut, WRITE_TIMEOUT_MS);
        return once;
    }

    /** Đã có kết quả (thật hoặc hết giờ): các bước sau không cần chạy nữa. */
    public boolean isDone() {
        return done;
    }

    /** Gọi khi hết giờ chờ. */
    public void timeOut() {
        onError(new NetworkTimeoutException());
    }
}
