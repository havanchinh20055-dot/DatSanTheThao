package vn.edu.hau.sporthub.ui.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Trạng thái của một thao tác mà màn hình đang chờ (MVVM).
 *
 * <p>Thao tác Firebase luôn chạy bất đồng bộ: lúc đầu đang tải, sau đó thành công hoặc lỗi.
 * Vì vậy ViewModel không đưa dữ liệu trần cho màn hình, mà đưa một {@code UiState}:
 * Fragment chỉ cần xem {@link #status} để hiện vòng xoay, hiện dữ liệu hoặc hiện thông báo lỗi.
 * Đối tượng không đổi sau khi tạo (bất biến), nên LiveData phát ra giá trị nào thì giữ đúng giá trị đó.
 *
 * @param <T> kiểu dữ liệu khi thành công
 */
public final class UiState<T> {

    public enum Status { LOADING, SUCCESS, ERROR }

    @NonNull public final Status status;
    /** Chỉ có khi {@link Status#SUCCESS}. */
    @Nullable public final T data;
    /** Chỉ có khi {@link Status#ERROR}: câu thông báo hiển thị cho người dùng. */
    @Nullable public final String message;

    private UiState(@NonNull Status status, @Nullable T data, @Nullable String message) {
        this.status = status;
        this.data = data;
        this.message = message;
    }

    public static <T> UiState<T> loading() {
        return new UiState<>(Status.LOADING, null, null);
    }

    public static <T> UiState<T> success(@Nullable T data) {
        return new UiState<>(Status.SUCCESS, data, null);
    }

    public static <T> UiState<T> error(@NonNull String message) {
        return new UiState<>(Status.ERROR, null, message);
    }
}
