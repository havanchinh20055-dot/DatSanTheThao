package vn.edu.hau.sporthub.ui.common;

import java.util.function.Supplier;

/**
 * Id của tài liệu đang được tạo (sân mới, lượt đặt mới). Tạo một lần rồi dùng lại cho mọi lần bấm: khi mất
 * mạng, lần ghi đầu báo hết giờ nhưng vẫn nằm trong hàng đợi của Firestore; nếu lần thử lại dùng id mới thì
 * có mạng sẽ thành hai bản giống nhau. Ghi lại cùng id chỉ chạm vào cùng một tài liệu.
 */
public final class PendingId {
    private String id;

    public String get(Supplier<String> newId) {
        if (id == null) {
            id = newId.get();
        }
        return id;
    }
}
