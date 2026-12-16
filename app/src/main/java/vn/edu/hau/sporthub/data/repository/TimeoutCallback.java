package vn.edu.hau.sporthub.data.repository;

/**
 * Bọc một callback để chỉ kết quả đến trước được dùng: kết quả thật hoặc hết giờ.
 * Cần vì lệnh ghi Firestore khi mất mạng không báo lỗi mà nằm chờ trong hàng đợi,
 * nên màn hình sẽ quay mãi nếu không có giới hạn thời gian.
 */
public class TimeoutCallback<T> implements ResultCallback<T> {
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

    /** Gọi khi hết giờ chờ. */
    public void timeOut() {
        onError(new NetworkTimeoutException());
    }
}
