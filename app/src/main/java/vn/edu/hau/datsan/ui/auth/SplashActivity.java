package vn.edu.hau.datsan.ui.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.ui.common.Navigator;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Màn khởi động: giữ logo tới khi CSDL sẵn sàng (lần đầu tạo dữ liệu mẫu), rồi điều hướng. */
public class SplashActivity extends AppCompatActivity {
    private volatile boolean ready;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splash = SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        splash.setKeepOnScreenCondition(() -> !ready);
        new Thread(() -> {
            ServiceLocator.warmUp(getApplicationContext());
            runOnUiThread(this::route);
        }, "db-warmup").start();
    }

    private void route() {
        ready = true;
        SessionManager session = new SessionManager(this);
        long id = session.userId();
        User user = id > 0 ? ServiceLocator.users().findById(id) : null;
        if (user == null) {
            session.logout();
            Navigator.openLogin(this);
        } else {
            Navigator.openHome(this, user.role);
        }
    }

}
