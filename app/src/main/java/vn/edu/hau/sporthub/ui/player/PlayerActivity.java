package vn.edu.hau.sporthub.ui.player;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.databinding.ActivityPlayerBinding;
import vn.edu.hau.sporthub.notify.Reminders;
import vn.edu.hau.sporthub.ui.common.AccessRoute;
import vn.edu.hau.sporthub.ui.common.BottomNavVisibility;
import vn.edu.hau.sporthub.ui.common.SessionGate;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Màn chính của người chơi: chứa NavHostFragment và thanh điều hướng dưới. */
public class PlayerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityPlayerBinding binding = ActivityPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        SystemBarInsets.padTopAndSides(binding.getRoot());

        // Nối BottomNavigationView với NavController: bấm tab nào thì chuyển tới đích có cùng id.
        // NavController tự lưu tab đang chọn khi xoay màn hình hoặc đổi giao diện sáng/tối.
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHost);
        NavController navController = host.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
        BottomNavVisibility.bind(navController, binding.bottomNav);

        // Bị Admin khoá (hoặc thu hồi duyệt) trong lúc đang dùng app: chuyển ngay sang màn trạng thái.
        SessionGate.watch(this, d -> d == AccessRoute.Destination.PLAYER);

        // Mở app mới (hoặc lần đồng bộ trước chưa thành công, kể cả sau khi hệ thống tắt app rồi khôi phục).
        if (savedInstanceState == null || Reminders.needsSync()) {
            syncReminders();
        }
    }

    /**
     * Mỗi lần mở app, hẹn lại nhắc giờ cho các lượt sắp tới (spec mục 7): vẫn nhắc đúng sau khi cài lại app,
     * đăng nhập máy khác, hoặc khi lượt được đặt/hủy trên máy khác. Lỗi thì bỏ qua, lần mở sau thử lại.
     */
    private void syncReminders() {
        String uid = ServiceLocator.auth().currentUid();
        if (uid != null) {
            ServiceLocator.bookings().getMine(uid, ResultCallback.of(Reminders::sync, e -> { }));
        }
    }
}
