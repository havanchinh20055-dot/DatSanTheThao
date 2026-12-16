package vn.edu.hau.datsan.ui.player;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Window;

import androidx.activity.EdgeToEdge;

import com.google.android.material.transition.platform.MaterialContainerTransformSharedElementCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.ui.common.AccountFragment;
import vn.edu.hau.datsan.ui.common.TabSwitcher;
import vn.edu.hau.datsan.ui.scan.ScanActivity;

/** Màn chính của người chơi: Trang chủ · Lịch đặt · [Quét QR] · Yêu thích · Tài khoản. */
public class PlayerMainActivity extends AppCompatActivity {
    private static final String EXTRA_SHOW_BOOKINGS = "show_bookings";
    private static final String EXTRA_MESSAGE = "message";

    private TabSwitcher tabs;
    private BottomNavigationView nav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Cho phép thẻ sân "nở" thành màn chi tiết (container transform giữa hai Activity).
        getWindow().requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);
        setExitSharedElementCallback(new MaterialContainerTransformSharedElementCallback());
        getWindow().setSharedElementsUseOverlay(false);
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
            handleIntent(getIntent());
        }
    }

    /** Về màn chính, mở tab Lịch đặt (tab Sắp tới) và báo một thông điệp. */
    public static void showBookings(Context ctx, String message) {
        ctx.startActivity(new Intent(ctx, PlayerMainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_SHOW_BOOKINGS, true)
                .putExtra(EXTRA_MESSAGE, message));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_SHOW_BOOKINGS, false)) return;
        intent.removeExtra(EXTRA_SHOW_BOOKINGS);
        selectTab(R.id.nav_bookings);
        if (tabs.currentFragment() instanceof MyBookingsFragment) {
            ((MyBookingsFragment) tabs.currentFragment()).showUpcoming();
        }
        String msg = intent.getStringExtra(EXTRA_MESSAGE);
        if (msg != null) {
            Snackbar.make(findViewById(R.id.container), msg, Snackbar.LENGTH_LONG)
                    .setAnchorView(R.id.scanFab).show();
        }
    }

    void showTab(int itemId) {
        if (itemId == R.id.nav_home) {
            tabs.show("home", HomeFragment::new);
        } else if (itemId == R.id.nav_bookings) {
            tabs.show("bookings", MyBookingsFragment::new);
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

    public void openScanner() {
        ScanActivity.start(this);
    }
}
