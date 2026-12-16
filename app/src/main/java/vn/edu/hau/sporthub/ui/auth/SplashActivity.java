package vn.edu.hau.sporthub.ui.auth;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;
import androidx.lifecycle.ViewModelProvider;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.ActivitySplashBinding;
import vn.edu.hau.sporthub.ui.common.HomeRouter;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;

/**
 * Màn khởi động: giữ màn chờ (logo) trong lúc kiểm tra đăng nhập và đọc hồ sơ,
 * rồi mở đúng nơi: Đăng nhập, Hoàn tất hồ sơ, giao diện người chơi hoặc chủ sân.
 * Nếu lỗi (thường do mất mạng) thì hiện nút Thử lại và Đăng xuất.
 */
public class SplashActivity extends AppCompatActivity {
    private SplashViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Phải gọi trước super.onCreate để hệ thống hiện màn chờ theo Theme.SportHub.Splash
        SplashScreen splash = SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        SystemBarInsets.padAll(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(SplashViewModel.class);
        // Giữ logo trên màn hình chừng nào chưa có lỗi để hiện (đang tải hoặc sắp chuyển màn)
        splash.setKeepOnScreenCondition(() -> {
            UiState<SplashViewModel.Route> s = viewModel.state().getValue();
            return s == null || s.status != UiState.Status.ERROR;
        });

        binding.errorState.setAction(R.string.action_retry, v -> viewModel.load());
        binding.signOutButton.setOnClickListener(v -> viewModel.signOut());

        viewModel.state().observe(this, state -> {
            boolean error = state.status == UiState.Status.ERROR;
            binding.errorGroup.setVisibility(error ? View.VISIBLE : View.GONE);
            if (error) {
                binding.errorState.set(R.drawable.ic_error_outline, R.string.splash_error_title, state.messageRes);
            } else if (state.status == UiState.Status.SUCCESS) {
                open(state.data);
            }
        });
    }

    private void open(SplashViewModel.Route route) {
        switch (route.kind) {
            case HOME:
                HomeRouter.open(this, route.role);
                break;
            case NEEDS_PROFILE:
                HomeRouter.openCompleteProfile(this);
                break;
            default:
                HomeRouter.openAuth(this);
        }
    }
}
