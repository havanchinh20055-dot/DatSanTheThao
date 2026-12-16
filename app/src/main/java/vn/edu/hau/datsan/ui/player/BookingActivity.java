package vn.edu.hau.datsan.ui.player;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.repo.BookingRepository;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.MoneyFormat;
import vn.edu.hau.datsan.util.PriceCalculator;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;
import vn.edu.hau.datsan.util.TimeRules;

/** Đặt sân: dải 7 ngày, lưới khung giờ, thanh tổng tiền, bảng xác nhận. */
public class BookingActivity extends AppCompatActivity implements SlotAdapter.Listener {
    public static final String EXTRA_COURT_ID = "court_id";
    private static final long REFRESH_MS = 60_000;
    private static final String STATE_DAY = "day";
    private static final String STATE_HOURS = "hours";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            reload();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    private long courtId;
    private Court court;
    private SlotPlanner planner;
    private SlotAdapter slotAdapter;
    private DayAdapter dayAdapter;
    private LocalDate today;
    private LocalDate day;
    private int[] restoreHours;
    private TextView summary;
    private TextView total;
    private MaterialButton continueButton;

    public static void start(Context ctx, long courtId) {
        ctx.startActivity(new Intent(ctx, BookingActivity.class).putExtra(EXTRA_COURT_ID, courtId));
    }

    @Override
    protected void onCreate(Bundle state) {
        EdgeToEdge.enable(this);
        super.onCreate(state);
        setContentView(R.layout.activity_booking);
        EdgeInsets.padSystemBars(findViewById(R.id.topBar), true, false);
        EdgeInsets.padSystemBars(findViewById(R.id.bottomBar), false, true);
        courtId = getIntent().getLongExtra(EXTRA_COURT_ID, -1);
        planner = new SlotPlanner(new SessionManager(this).userId());
        today = LocalDate.now();
        day = today;
        if (state != null) {
            String d = state.getString(STATE_DAY);
            if (d != null) day = LocalDate.parse(d);
            restoreHours = state.getIntArray(STATE_HOURS);
        }

        summary = findViewById(R.id.summary);
        total = findViewById(R.id.total);
        continueButton = findViewById(R.id.continueButton);
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        continueButton.setOnClickListener(v -> openConfirm());

        RecyclerView days = findViewById(R.id.days);
        days.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        dayAdapter = new DayAdapter();
        days.setAdapter(dayAdapter);

        RecyclerView slots = findViewById(R.id.slots);
        slots.setLayoutManager(new GridLayoutManager(this, 3));
        slots.setItemAnimator(null);
        slotAdapter = new SlotAdapter(planner, this);
        slots.setAdapter(slotAdapter);

        buildLegend();
        ((TextView) findViewById(R.id.peakNote)).setText(getString(R.string.booking_peak_note,
                DateText.hour(PriceCalculator.PEAK_START), DateText.hour(PriceCalculator.PEAK_LAST_START + 1)));

        getSupportFragmentManager().setFragmentResultListener(BookingConfirmSheet.REQUEST, this,
                (key, result) -> onBookResult(BookingRepository.BookStatus.valueOf(
                        result.getString(BookingConfirmSheet.KEY_STATUS))));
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
        ((TextView) findViewById(R.id.courtName)).setText(court.name);
        slotAdapter.setPrices(court.priceNormal, court.pricePeak);
        handler.removeCallbacks(tick);
        tick.run();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(STATE_DAY, day.toString());
        List<Integer> sel = planner.selection();
        int[] arr = new int[sel.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = sel.get(i);
        out.putIntArray(STATE_HOURS, arr);
    }

    /** Tải lại lượt đặt của ngày đang xem (gọi lúc mở và mỗi phút). */
    private void reload() {
        LocalDate now = LocalDate.now();
        if (!now.equals(today)) {
            // Qua ngày mới: dải 7 ngày dịch theo.
            today = now;
            dayAdapter.notifyDataSetChanged();
        }
        if (day.isBefore(today)) day = today;
        List<Booking> list = ServiceLocator.bookings().activeForCourtOnDate(courtId, day);
        boolean dropped = planner.load(day, list, LocalDateTime.now());
        if (restoreHours != null) {
            for (int h : restoreHours) planner.toggle(h);
            restoreHours = null;
        }
        if (dropped) snack(R.string.selection_dropped);
        slotAdapter.refreshStates();
        updateBottomBar();
    }

    private void selectDay(LocalDate d) {
        if (d.equals(day)) return;
        LocalDate old = day;
        day = d;
        dayAdapter.notifyItemChanged((int) (old.toEpochDay() - today.toEpochDay()));
        dayAdapter.notifyItemChanged((int) (d.toEpochDay() - today.toEpochDay()));
        reload();
    }

    @Override
    public void onSlotTap(int hour) {
        SlotPlanner.Pick r = planner.toggle(hour);
        if (r == SlotPlanner.Pick.NOT_CONTIGUOUS) snack(R.string.not_contiguous);
        slotAdapter.refreshStates();
        updateBottomBar();
    }

    private void updateBottomBar() {
        int start = planner.startHour();
        int end = planner.endHour();
        boolean any = start >= 0;
        continueButton.setEnabled(any && court != null && court.open);
        if (!any) {
            summary.setText(R.string.booking_pick_hint);
            total.setText(MoneyFormat.full(0));
            total.setTextColor(ContextCompat.getColor(this, R.color.ds_text_tertiary));
            return;
        }
        summary.setText(getString(R.string.booking_summary, end - start, DateText.hourRange(start, end)));
        total.setTextColor(ContextCompat.getColor(this, R.color.ds_accent_strong));
        total.setText(MoneyFormat.full(PriceCalculator.totalPrice(start, end, court.priceNormal, court.pricePeak)));
    }

    private void openConfirm() {
        if (planner.startHour() < 0 || getSupportFragmentManager().findFragmentByTag("confirm") != null) return;
        BookingConfirmSheet.newInstance(courtId, day, planner.startHour(), planner.endHour())
                .show(getSupportFragmentManager(), "confirm");
    }

    private void onBookResult(BookingRepository.BookStatus status) {
        switch (status) {
            case OK:
                PlayerMainActivity.showBookings(this, getString(R.string.book_ok));
                finish();
                break;
            case CONFLICT:
                planner.clear();
                reload();
                snack(R.string.book_conflict);
                break;
            case PAST:
                planner.clear();
                reload();
                snack(R.string.book_past);
                break;
            case COURT_CLOSED:
                court = ServiceLocator.courts().findById(courtId);
                updateBottomBar();
                snack(R.string.book_closed);
                break;
        }
    }

    private void snack(int res) {
        Snackbar.make(findViewById(R.id.root), res, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.bottomBar).show();
    }

    private void buildLegend() {
        ChipGroup g = findViewById(R.id.legend);
        legend(g, R.string.legend_free, R.color.ds_card, R.color.ds_slot_border);
        legend(g, R.string.legend_taken, R.color.ds_slot_taken, 0);
        legend(g, R.string.legend_mine, R.color.ds_accent_soft, R.color.ds_accent);
        legend(g, R.string.legend_selected, R.color.ds_accent, 0);
        legend(g, R.string.legend_past, R.color.ds_divider, 0);
    }

    private void legend(ChipGroup g, int label, int fill, int stroke) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextAppearance(R.style.TextAppearance_DatSan_LabelSmall);
        t.setTextColor(ContextCompat.getColor(this, R.color.ds_text_secondary));
        android.graphics.drawable.GradientDrawable dot = new android.graphics.drawable.GradientDrawable();
        int px = Math.round(getResources().getDisplayMetrics().density * 12);
        dot.setSize(px, px);
        dot.setCornerRadius(px / 4f);
        dot.setColor(ContextCompat.getColor(this, fill));
        if (stroke != 0) {
            dot.setStroke(Math.round(getResources().getDisplayMetrics().density * 1.5f),
                    ContextCompat.getColor(this, stroke));
        }
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
        t.setCompoundDrawablePadding(Math.round(getResources().getDisplayMetrics().density * 6));
        t.setGravity(android.view.Gravity.CENTER_VERTICAL);
        g.addView(t);
    }

    /** Dải 7 ngày: hôm nay + 6 ngày tới. */
    private class DayAdapter extends RecyclerView.Adapter<DayAdapter.Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_day, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            LocalDate d = today.plusDays(position);
            boolean on = d.equals(day);
            Context ctx = h.itemView.getContext();
            h.weekday.setText(position == 0 ? getString(R.string.day_today) : DateText.weekdayShort(d.getDayOfWeek()));
            h.number.setText(String.valueOf(d.getDayOfMonth()));
            h.itemView.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx,
                    on ? R.color.ds_accent : R.color.ds_card)));
            h.weekday.setTextColor(ContextCompat.getColor(ctx, on ? R.color.ds_on_accent : R.color.ds_text_secondary));
            h.number.setTextColor(ContextCompat.getColor(ctx, on ? R.color.ds_on_accent : R.color.ds_text));
            h.itemView.setSelected(on);
            h.itemView.setContentDescription(DateText.full(d));
            h.itemView.setOnClickListener(v -> selectDay(d));
        }

        @Override
        public int getItemCount() {
            return TimeRules.BOOKING_DAYS;
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView weekday;
            final TextView number;

            Holder(View v) {
                super(v);
                weekday = v.findViewById(R.id.weekday);
                number = v.findViewById(R.id.dayNumber);
            }
        }
    }
}
