package vn.edu.hau.datsan.ui.owner;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.ui.common.AccountFragment;
import vn.edu.hau.datsan.ui.common.PlaceholderFragment;
import vn.edu.hau.datsan.ui.common.TabSwitcher;

/** Màn chính của chủ sân: Tổng quan · Lịch đặt · Sân của tôi · Thống kê · Tài khoản. */
public class OwnerMainActivity extends AppCompatActivity {
    private TabSwitcher tabs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_main);
        tabs = new TabSwitcher(getSupportFragmentManager(), R.id.container);
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        if (savedInstanceState == null) {
            showTab(R.id.nav_dashboard);
        }
    }

    void showTab(int itemId) {
        if (itemId == R.id.nav_dashboard) {
            tabs.show("dashboard", () -> PlaceholderFragment.of(getString(R.string.nav_dashboard)));
        } else if (itemId == R.id.nav_schedule) {
            tabs.show("schedule", () -> PlaceholderFragment.of(getString(R.string.nav_schedule)));
        } else if (itemId == R.id.nav_courts) {
            tabs.show("courts", MyCourtsFragment::new);
        } else if (itemId == R.id.nav_stats) {
            tabs.show("stats", () -> PlaceholderFragment.of(getString(R.string.nav_stats)));
        } else if (itemId == R.id.nav_account) {
            tabs.show("account", AccountFragment::new);
        }
    }
}
