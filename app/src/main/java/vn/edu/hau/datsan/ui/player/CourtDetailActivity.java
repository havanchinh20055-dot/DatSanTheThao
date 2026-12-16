package vn.edu.hau.datsan.ui.player;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.transition.platform.MaterialContainerTransform;
import com.google.android.material.transition.platform.MaterialContainerTransformSharedElementCallback;

import java.time.LocalDateTime;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Amenity;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.ui.common.CourtCover;
import vn.edu.hau.datsan.util.MoneyFormat;
import vn.edu.hau.datsan.util.PriceCalculator;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;
import vn.edu.hau.datsan.util.TimeRules;

/** Chi tiết sân: bìa lớn, thông tin, tiện ích, giá, tình trạng hôm nay, nút Đặt sân. */
public class CourtDetailActivity extends AppCompatActivity {
    public static final String EXTRA_COURT_ID = "court_id";
    private static final String EXTRA_SHARED = "shared";

    private long courtId;
    private long userId;
    private Court court;
    private MaterialButton favButton;
    private boolean lightBars;
    private int statusBarHeight;

    public static void start(Context ctx, long courtId) {
        ctx.startActivity(new Intent(ctx, CourtDetailActivity.class).putExtra(EXTRA_COURT_ID, courtId));
    }

    /** Mở chi tiết với hiệu ứng thẻ sân nở thành màn chi tiết (Material container transform). */
    public static void start(Activity from, long courtId, View card) {
        Intent i = new Intent(from, CourtDetailActivity.class).putExtra(EXTRA_COURT_ID, courtId)
                .putExtra(EXTRA_SHARED, true);
        ActivityOptions o = ActivityOptions.makeSceneTransitionAnimation(from, card, transitionName(courtId));
        from.startActivity(i, o.toBundle());
    }

    public static String transitionName(long courtId) {
        return "court_" + courtId;
    }

    private MaterialContainerTransform containerTransform(long ms) {
        MaterialContainerTransform t = new MaterialContainerTransform();
        t.addTarget(android.R.id.content);
        t.setDuration(ms);
        t.setAllContainerColors(ContextCompat.getColor(this, R.color.ds_bg));
        t.setFadeMode(MaterialContainerTransform.FADE_MODE_THROUGH);
        return t;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        courtId = getIntent().getLongExtra(EXTRA_COURT_ID, -1);
        boolean shared = getIntent().getBooleanExtra(EXTRA_SHARED, false);
        if (shared) {
            getWindow().requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);
            setEnterSharedElementCallback(new MaterialContainerTransformSharedElementCallback());
            getWindow().setSharedElementEnterTransition(containerTransform(420));
            getWindow().setSharedElementReturnTransition(containerTransform(300));
        }
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_court_detail);
        if (shared) findViewById(android.R.id.content).setTransitionName(transitionName(courtId));
        userId = new SessionManager(this).userId();
        lightBars = getResources().getBoolean(R.bool.ds_light_bars);

        View topButtons = findViewById(R.id.topButtons);
        View bottomBar = findViewById(R.id.bottomBar);
        final int topPad = topButtons.getPaddingTop();
        final int bottomPad = bottomBar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            statusBarHeight = bars.top;
            topButtons.setPadding(topButtons.getPaddingLeft(), topPad + bars.top,
                    topButtons.getPaddingRight(), topButtons.getPaddingBottom());
            bottomBar.setPadding(bottomBar.getPaddingLeft(), bottomBar.getPaddingTop(),
                    bottomBar.getPaddingRight(), bottomPad + bars.bottom);
            return insets;
        });

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        favButton = findViewById(R.id.favButton);
        favButton.setOnClickListener(v -> toggleFavorite());
        findViewById(R.id.bookButton).setOnClickListener(v -> openBooking());

        // Trên ảnh bìa dùng biểu tượng thanh trạng thái màu sáng; cuộn qua ảnh thì trả về như cũ.
        View cover = findViewById(R.id.cover);
        NestedScrollView scroll = findViewById(R.id.scroll);
        setStatusIconsDark(false);
        scroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, x, y, ox, oy) -> {
            boolean overCover = y < cover.getHeight() - statusBarHeight - dp(28);
            setStatusIconsDark(!overCover && lightBars);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        court = ServiceLocator.courts().findById(courtId);
        if (court == null || court.deleted) {
            Toast.makeText(this, R.string.court_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        bind();
    }

    private void bind() {
        ((CourtCover) findViewById(R.id.cover)).setCourt(court);
        findViewById(R.id.closedBadge).setVisibility(court.open ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.name)).setText(court.name);
        ((TextView) findViewById(R.id.rating)).setText(court.hasRatings()
                ? getString(R.string.rating_full, court.rating, court.ratingCount)
                : getString(R.string.rating_none));
        ((TextView) findViewById(R.id.address)).setText(court.fullAddress());
        bindChips();

        ((TextView) findViewById(R.id.priceNormal)).setText(
                getString(R.string.price_per_hour, MoneyFormat.full(court.priceNormal)));
        ((TextView) findViewById(R.id.peakLabel)).setText(getString(R.string.price_peak,
                PriceCalculator.PEAK_START, PriceCalculator.PEAK_LAST_START + 1));
        ((TextView) findViewById(R.id.pricePeak)).setText(
                getString(R.string.price_per_hour, MoneyFormat.full(court.pricePeak)));
        ((TextView) findViewById(R.id.openHours)).setText(
                getString(R.string.open_hours, TimeRules.OPEN_HOUR, TimeRules.CLOSE_HOUR));
        ((TextView) findViewById(R.id.priceFrom)).setText(CourtAdapter.priceText(this,
                Math.min(court.priceNormal, court.pricePeak)));
        bindToday();

        MaterialButton book = findViewById(R.id.bookButton);
        book.setEnabled(court.open);
        book.setText(court.open ? R.string.book_now : R.string.court_closed);
        bindFavorite(false);
    }

    private void bindChips() {
        ChipGroup group = findViewById(R.id.infoChips);
        group.removeAllViews();
        if (court.courtType != null && !court.courtType.isEmpty()) {
            group.addView(infoChip(court.courtType, court.sport.iconRes));
        }
        for (Amenity a : court.amenities) group.addView(infoChip(getString(a.labelRes), a.iconRes));
    }

    private Chip infoChip(String text, int iconRes) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_info_chip,
                findViewById(R.id.infoChips), false);
        chip.setText(text);
        chip.setChipIconResource(iconRes);
        return chip;
    }

    private void bindToday() {
        TextView title = findViewById(R.id.todayTitle);
        TextView desc = findViewById(R.id.todayDesc);
        ImageView icon = findViewById(R.id.todayIcon);
        int fg = R.color.ds_accent_strong;
        int bg = R.color.ds_accent_soft;
        if (!court.open) {
            title.setText(R.string.closed_title);
            desc.setText(R.string.closed_desc);
            icon.setImageResource(R.drawable.ic_info);
            fg = R.color.ds_bad_fg;
            bg = R.color.ds_bad_bg;
        } else {
            LocalDateTime now = LocalDateTime.now();
            int free = ServiceLocator.bookings().freeSlotsToday(courtId, now);
            Integer next = ServiceLocator.bookings().nextFreeHourToday(courtId, now);
            icon.setImageResource(R.drawable.ic_calendar);
            if (free > 0 && next != null) {
                title.setText(getString(R.string.today_free, free));
                desc.setText(getString(R.string.today_next, next));
            } else {
                title.setText(R.string.today_full);
                desc.setText(R.string.today_full_desc);
                fg = R.color.ds_wait_fg;
                bg = R.color.ds_wait_bg;
            }
        }
        icon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, fg)));
        icon.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, bg)));
    }

    private void bindFavorite(boolean animate) {
        boolean on = ServiceLocator.favorites().isFavorite(userId, courtId);
        favButton.setIconResource(on ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        favButton.setIconTint(ColorStateList.valueOf(ContextCompat.getColor(this,
                on ? R.color.ds_heart : R.color.ds_overlay_icon)));
        favButton.setContentDescription(getString(on ? R.string.fav_remove : R.string.fav_add));
        if (animate) CourtAdapter.pop(favButton);
    }

    private void toggleFavorite() {
        favButton.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        boolean on = ServiceLocator.favorites().toggle(userId, courtId);
        bindFavorite(true);
        Snackbar.make(findViewById(R.id.root), on ? R.string.fav_added : R.string.fav_removed,
                Snackbar.LENGTH_SHORT).setAnchorView(R.id.bottomBar).show();
    }

    void openBooking() {
        if (court != null && court.open) BookingActivity.start(this, courtId);
    }

    private void setStatusIconsDark(boolean dark) {
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (c.isAppearanceLightStatusBars() != dark) c.setAppearanceLightStatusBars(dark);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
