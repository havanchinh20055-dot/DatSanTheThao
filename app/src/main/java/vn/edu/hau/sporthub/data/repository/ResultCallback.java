package vn.edu.hau.sporthub.data.repository;

/** Kết quả của một thao tác Firebase. Luôn được gọi trên main thread. */
public interface ResultCallback<T> {
    void onSuccess(T value);

    void onError(Exception e);
}
