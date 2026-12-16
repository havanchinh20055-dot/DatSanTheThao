package vn.edu.hau.sporthub.ui.owner;

import java.util.function.Supplier;

/**
 * Id của sân đang được thêm. Tạo một lần rồi dùng lại cho mọi lần bấm Lưu: khi mất mạng, lần ghi đầu
 * báo hết giờ nhưng vẫn nằm trong hàng đợi của Firestore; nếu lần thử lại dùng id mới thì có mạng sẽ
 * thành hai sân giống nhau. Ghi lại cùng id chỉ là ghi đè cùng một tài liệu.
 */
final class PendingId {
    private String id;

    String get(Supplier<String> newId) {
        if (id == null) {
            id = newId.get();
        }
        return id;
    }
}
