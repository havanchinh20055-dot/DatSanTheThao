package vn.edu.hau.sporthub.ui.owner;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.ActivityOwnerBinding;
import vn.edu.hau.sporthub.ui.common.AccessRoute;
import vn.edu.hau.sporthub.ui.common.BottomNavVisibility;
import vn.edu.hau.sporthub.ui.common.SessionGate;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;

/** Màn chính của chủ sân: chứa NavHostFragment và thanh điều hướng dưới. */
public class OwnerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityOwnerBinding binding = ActivityOwnerBinding.inflate(getLayoutInflater());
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
        SessionGate.watch(this, d -> d == AccessRoute.Destination.OWNER);
    }
}
