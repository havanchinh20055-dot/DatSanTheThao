package vn.edu.hau.sporthub.ui.auth;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import vn.edu.hau.sporthub.ui.player.PlayerActivity;

/**
 * Màn khởi động. Giai đoạn 0: luôn mở giao diện người chơi.
 * Giai đoạn 1 sẽ kiểm tra đăng nhập và mở đúng giao diện theo vai trò.
 */
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Phải gọi trước super.onCreate để hệ thống hiện màn chờ theo Theme.SportHub.Splash
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        startActivity(new Intent(this, PlayerActivity.class));
        finish();
    }
}
