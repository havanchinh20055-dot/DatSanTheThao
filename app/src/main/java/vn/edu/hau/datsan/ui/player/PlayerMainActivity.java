package vn.edu.hau.datsan.ui.player;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.ui.common.AccountFragment;
import vn.edu.hau.datsan.ui.common.PlaceholderFragment;
import vn.edu.hau.datsan.ui.common.TabSwitcher;

/** Màn chính của người chơi: Trang chủ · Lịch đặt · [Quét QR] · Yêu thích · Tài khoản. */
public class PlayerMainActivity extends AppCompatActivity {
    private TabSwitcher tabs;
    private BottomNavigationView nav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player_main);
        tabs = new TabSwitcher(getSupportFragmentManager(), R.id.container);
        nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        findViewById(R.id.scanFab).setOnClickListener(v -> openScanner());
        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_home);
            showTab(R.id.nav_home);
        }
    }

    void showTab(int itemId) {
        if (itemId == R.id.nav_home) {
            tabs.show("home", HomeFragment::new);
        } else if (itemId == R.id.nav_bookings) {
            tabs.show("bookings", () -> PlaceholderFragment.of(getString(R.string.nav_bookings)));
        } else if (itemId == R.id.nav_favorites) {
            tabs.show("favorites", FavoritesFragment::new);
        } else if (itemId == R.id.nav_account) {
            tabs.show("account", AccountFragment::new);
        }
    }

    /** Chuyển tab từ trong một tab khác (ví dụ "Khám phá sân" ở Yêu thích). */
    public void selectTab(int itemId) {
        nav.setSelectedItemId(itemId);
    }

    void openScanner() {
        // Task 7: mở ScanActivity
    }
}
