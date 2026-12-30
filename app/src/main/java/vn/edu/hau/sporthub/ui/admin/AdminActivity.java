package vn.edu.hau.sporthub.ui.admin;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.badge.BadgeDrawable;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.ActivityAdminBinding;
import vn.edu.hau.sporthub.ui.common.AccessRoute;
import vn.edu.hau.sporthub.ui.common.BottomNavVisibility;
import vn.edu.hau.sporthub.ui.common.SessionGate;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;

/**
 * Màn chính của Quản trị viên: 4 tab Tổng quan / Duyệt chủ sân / Người dùng / Tài khoản.
 * Tab Duyệt có badge đỏ đếm hồ sơ chờ duyệt, cập nhật realtime theo AdminViewModel.
 */
public class AdminActivity extends AppCompatActivity {
    private ActivityAdminBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        SystemBarInsets.padTopAndSides(binding.getRoot());

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.navHost);
        NavController navController = host.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
        BottomNavVisibility.bind(navController, binding.bottomNav);

        // Tài khoản bị hạ quyền trên Console (không còn là admin): chuyển ngay sang đúng khu
        SessionGate.watch(this, d -> d == AccessRoute.Destination.ADMIN);

        BadgeDrawable badge = binding.bottomNav.getOrCreateBadge(R.id.adminApprovalsFragment);
        badge.setBackgroundColor(ContextCompat.getColor(this, R.color.sh_bad_fg));
        badge.setBadgeTextColor(ContextCompat.getColor(this, R.color.sh_bg));
        badge.setVisible(false);
        AdminViewModel viewModel = new ViewModelProvider(this).get(AdminViewModel.class);
        viewModel.overview().observe(this, o -> {
            int n = o == null ? 0 : o.pendingOwners;
            badge.setNumber(n);
            badge.setVisible(n > 0);
        });
    }

    /** Chuyển sang một tab (như bấm vào thanh tab dưới). */
    void openTab(@IdRes int tabId) {
        binding.bottomNav.setSelectedItemId(tabId);
    }

    /** Mở Chi tiết người dùng từ tab Duyệt hoặc Người dùng (bỏ qua lần bấm thứ hai khi đã chuyển màn). */
    static void openUser(Fragment from, String uid) {
        NavController nav = NavHostFragment.findNavController(from);
        NavDestination cur = nav.getCurrentDestination();
        if (cur != null && (cur.getId() == R.id.adminApprovalsFragment || cur.getId() == R.id.adminUsersFragment)) {
            Bundle args = new Bundle();
            args.putString(UserDetailFragment.ARG_UID, uid);
            nav.navigate(R.id.toUserDetail, args);
        }
    }
}
