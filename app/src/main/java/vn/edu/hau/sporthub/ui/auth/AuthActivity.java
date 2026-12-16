package vn.edu.hau.sporthub.ui.auth;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.ActivityAuthBinding;

/** Khu đăng nhập/đăng ký. Mỗi màn con là một Fragment trong auth_nav_graph. */
public class AuthActivity extends AppCompatActivity {
    /** true: mở thẳng màn "Hoàn tất hồ sơ" (tài khoản đã đăng nhập nhưng chưa có users/{uid}). */
    public static final String EXTRA_COMPLETE_PROFILE = "completeProfile";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityAuthBinding binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Chỉ điều hướng lần đầu; khi xoay màn hình NavController tự khôi phục màn đang mở.
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_COMPLETE_PROFILE, false)) {
            NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                    .findFragmentById(R.id.navHost);
            NavController nav = host.getNavController();
            Bundle args = new Bundle();
            args.putBoolean(RegisterFragment.ARG_COMPLETE_PROFILE, true);
            nav.navigate(R.id.registerFragment, args);
        }
    }
}
