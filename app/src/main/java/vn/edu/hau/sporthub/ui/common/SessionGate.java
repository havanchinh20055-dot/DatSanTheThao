package vn.edu.hau.sporthub.ui.common;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.util.function.Predicate;

/**
 * Gắn vào mỗi khu của app (người chơi, chủ sân, Admin, màn trạng thái): khi trạng thái tài khoản đổi
 * (ví dụ đang dùng app thì bị Admin khoá), chuyển ngay sang đúng màn. stays = các đích mà khu này phục vụ.
 * INVALID (hồ sơ hỏng) thì không tự chuyển, để người dùng vẫn đăng xuất được.
 */
public final class SessionGate {
    private SessionGate() {
    }

    public static SessionViewModel watch(AppCompatActivity activity, Predicate<AccessRoute.Destination> stays) {
        SessionViewModel session = new ViewModelProvider(activity).get(SessionViewModel.class);
        session.destination().observe(activity, d -> {
            if (d != null && d != AccessRoute.Destination.INVALID && !stays.test(d) && !activity.isFinishing()) {
                HomeRouter.open(activity, d);
            }
        });
        return session;
    }
}
