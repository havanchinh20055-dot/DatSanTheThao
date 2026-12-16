package vn.edu.hau.sporthub.data.repository;

import java.util.function.Consumer;

/** Kết quả của một thao tác Firebase. Luôn được gọi trên main thread. */
public interface ResultCallback<T> {
    void onSuccess(T value);

    void onError(Exception e);

    /** Viết gọn bằng hai lambda: ResultCallback.of(v -> ..., e -> ...). */
    static <T> ResultCallback<T> of(Consumer<T> onSuccess, Consumer<Exception> onError) {
        return new ResultCallback<T>() {
            @Override
            public void onSuccess(T value) {
                onSuccess.accept(value);
            }

            @Override
            public void onError(Exception e) {
                onError.accept(e);
            }
        };
    }
}
