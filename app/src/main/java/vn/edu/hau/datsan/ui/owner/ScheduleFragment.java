package vn.edu.hau.datsan.ui.owner;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.ui.common.DayStripAdapter;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.EmptyStateView;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;
import vn.edu.hau.datsan.util.TimeRules;

/**
 * Lịch đặt của chủ sân: chọn ngày (lùi 30 ngày, tới +6), lưới giờ × sân.
 * Ô có lượt đặt tô màu theo trạng thái và bấm để xem chi tiết; ô trống chỉ để nhìn.
 */
public class ScheduleFragment extends Fragment {
    private static final int PAST_DAYS = 30;
    private static final int FUTURE_DAYS = 6;
    private static final long REFRESH_MS = 60_000;
    private static final String STATE_DAY = "day";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (getView() != null && !isHidden()) {
                if (!LocalDate.now().equals(today)) setupDays(LocalDate.now());
                else reload();
            }
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    private long ownerId;
    private LocalDate today;
    private LocalDate selected;
    private DayStripAdapter dayAdapter;
    private RecyclerView days;
    private TextView subtitle;
    private View todayButton;
    private View legend;
    private View courtHeader;
    private NestedScrollView vScroll;
    private HorizontalScrollView headerScroll;
    private HorizontalScrollView bodyScroll;
    private LinearLayout headerRow;
    private LinearLayout hourColumn;
    private LinearLayout columns;
    private EmptyStateView empty;
    /** Cuộn tới giờ hiện tại sau lần dựng lưới kế tiếp (khi mở màn hoặc đổi ngày). */
    private boolean scrollToNowPending = true;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.fragment_schedule, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        ownerId = new SessionManager(requireContext()).userId();
        if (state != null && state.getString(STATE_DAY) != null) selected = LocalDate.parse(state.getString(STATE_DAY));
        // Đệm ở gốc: khi phần đầu thu lại, lưới dừng ngay dưới thanh trạng thái.
        EdgeInsets.padSystemBars(v, true, false);
        subtitle = v.findViewById(R.id.subtitle);
        todayButton = v.findViewById(R.id.todayButton);
        legend = v.findViewById(R.id.legend);
        courtHeader = v.findViewById(R.id.courtHeader);
        vScroll = v.findViewById(R.id.vScroll);
        headerScroll = v.findViewById(R.id.headerScroll);
        bodyScroll = v.findViewById(R.id.bodyScroll);
        headerRow = v.findViewById(R.id.headerRow);
        hourColumn = v.findViewById(R.id.hourColumn);
        columns = v.findViewById(R.id.columns);
        empty = v.findViewById(R.id.empty);
        empty.set(R.drawable.ic_calendar, R.string.sched_empty_title, R.string.sched_empty_msg);

        days = v.findViewById(R.id.days);
        days.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));

        // Hàng tên sân và lưới cuộn ngang cùng nhau.
        bodyScroll.setOnScrollChangeListener((sv, x, y, ox, oy) -> {
            if (headerScroll.getScrollX() != x) headerScroll.scrollTo(x, 0);
        });
        headerScroll.setOnScrollChangeListener((sv, x, y, ox, oy) -> {
            if (bodyScroll.getScrollX() != x) bodyScroll.scrollTo(x, 0);
        });

        todayButton.setOnClickListener(x -> select(today, true));
        getChildFragmentManager().setFragmentResultListener(BookingDetailSheet.REQUEST, getViewLifecycleOwner(),
                (key, result) -> {
                    reload();
                    String msg = result.getString(BookingDetailSheet.KEY_MESSAGE);
                    if (msg != null) {
                        Snackbar.make(requireView(), msg, Snackbar.LENGTH_LONG)
                                .setAnchorView(requireActivity().findViewById(R.id.bottomNav)).show();
                    }
                });

        setupDays(LocalDate.now());
    }

    /** Dựng dải ngày quanh {@code newToday}; giữ ngày đang chọn nếu còn trong dải. */
    private void setupDays(LocalDate newToday) {
        today = newToday;
        LocalDate first = today.minusDays(PAST_DAYS);
        LocalDate last = today.plusDays(FUTURE_DAYS);
        if (selected == null || selected.isBefore(first) || selected.isAfter(last)) selected = today;
        dayAdapter = new DayStripAdapter(first, PAST_DAYS + FUTURE_DAYS + 1, today, selected,
                d -> select(d, false));
        days.setAdapter(dayAdapter);
        revealDay(selected);
        reload();
    }

    private void select(LocalDate d, boolean scrollStrip) {
        dayAdapter.setSelected(d);
        selected = d;
        scrollToNowPending = true;
        if (scrollStrip) revealDay(d);
        reload();
    }

    /** Đưa ngày vào giữa dải (ngày đã qua nằm bên trái). */
    private void revealDay(LocalDate d) {
        int pos = dayAdapter.positionOf(d);
        days.post(() -> {
            LinearLayoutManager lm = (LinearLayoutManager) days.getLayoutManager();
            if (lm != null) lm.scrollToPositionWithOffset(pos, days.getWidth() / 2 - dp(28));
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        if (selected != null) out.putString(STATE_DAY, selected.toString());
    }

    @Override
    public void onResume() {
        super.onResume();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, REFRESH_MS);
        if (!isHidden() && getView() != null) {
            if (!LocalDate.now().equals(today)) setupDays(LocalDate.now());
            else reload();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden && getView() != null) reload();
    }

    private void reload() {
        LocalDateTime now = LocalDateTime.now();
        List<Court> courts = ServiceLocator.courts().listByOwner(ownerId);
        List<BookingDetails> list = ServiceLocator.bookings().forOwnerOnDate(ownerId, selected);

        // Cột theo thứ tự sân; sân đã xóa nhưng còn lượt đặt ngày này vẫn có cột riêng ở cuối.
        Map<Long, Court> cols = new LinkedHashMap<>();
        for (Court c : courts) cols.put(c.id, c);
        Map<Long, List<Booking>> byCourt = new LinkedHashMap<>();
        for (BookingDetails d : list) {
            if (!cols.containsKey(d.court.id)) cols.put(d.court.id, d.court);
            List<Booking> l = byCourt.get(d.court.id);
            if (l == null) byCourt.put(d.court.id, l = new ArrayList<>());
            l.add(d.booking);
        }
        Map<Long, String> names = new LinkedHashMap<>();
        for (BookingDetails d : list) names.put(d.booking.id, d.user.fullName);

        String day = DateText.full(selected);
        subtitle.setText(list.isEmpty() ? getString(R.string.sched_subtitle_none, day)
                : getString(R.string.sched_subtitle, day, list.size()));
        todayButton.setVisibility(selected.equals(today) ? View.INVISIBLE : View.VISIBLE);

        boolean none = cols.isEmpty();
        empty.reveal(none);
        legend.setVisibility(none ? View.GONE : View.VISIBLE);
        courtHeader.setVisibility(none ? View.GONE : View.VISIBLE);
        vScroll.setVisibility(none ? View.GONE : View.VISIBLE);
        if (none) return;

        int colW = columnWidth(cols.size());
        buildHeader(new ArrayList<>(cols.values()), colW);
        buildHours(now);
        columns.removeAllViews();
        int i = 0;
        for (Court c : cols.values()) {
            List<Booking> bs = byCourt.get(c.id);
            LinearLayout col = buildColumn(c, bs == null ? new ArrayList<>() : bs, names, colW, now);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(colW, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i++ > 0) lp.setMarginStart(gap());
            columns.addView(col, lp);
        }

        if (scrollToNowPending) {
            scrollToNowPending = false;
            int target = selected.equals(today) ? Math.max(TimeRules.OPEN_HOUR, now.getHour() - 1) : TimeRules.OPEN_HOUR;
            int y = (Math.min(target, TimeRules.CLOSE_HOUR - 1) - TimeRules.OPEN_HOUR) * (row() + gap());
            vScroll.post(() -> vScroll.scrollTo(0, y));
        }
    }

    /** Ít sân (≤ 3) thì chia đều bề ngang; nhiều sân thì mỗi cột tối thiểu 120dp và cuộn ngang. */
    private int columnWidth(int n) {
        int avail = getResources().getDisplayMetrics().widthPixels
                - getResources().getDimensionPixelSize(R.dimen.sched_hour_col)
                - getResources().getDimensionPixelSize(R.dimen.screen_padding);
        int fit = (avail - (n - 1) * gap()) / n;
        return n <= 3 ? fit : Math.max(fit, getResources().getDimensionPixelSize(R.dimen.sched_col_min));
    }

    private void buildHeader(List<Court> courts, int colW) {
        headerRow.removeAllViews();
        Context ctx = requireContext();
        for (int i = 0; i < courts.size(); i++) {
            Court c = courts.get(i);
            String[] parts = ScheduleGrid.splitCourtName(c.name);
            boolean dim = c.deleted || !c.open;
            LinearLayout box = new LinearLayout(ctx);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            box.setPadding(dp(4), 0, dp(4), dp(6));
            if (parts[0] != null) {
                TextView venue = line(parts[0], R.style.TextAppearance_DatSan_LabelSmall, color(R.color.ds_text_tertiary));
                venue.setGravity(Gravity.CENTER_HORIZONTAL);
                box.addView(venue, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            TextView t = line(c.deleted ? getString(R.string.sched_court_deleted, parts[1]) : parts[1],
                    R.style.TextAppearance_DatSan_LabelLarge, color(dim ? R.color.ds_text_tertiary : R.color.ds_text));
            t.setMaxLines(parts[0] == null ? 2 : 1);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            box.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            box.setContentDescription(c.deleted ? getString(R.string.sched_court_deleted, c.name) : c.name);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(colW, ViewGroup.LayoutParams.MATCH_PARENT);
            if (i > 0) lp.setMarginStart(gap());
            headerRow.addView(box, lp);
        }
    }

    private void buildHours(LocalDateTime now) {
        hourColumn.removeAllViews();
        boolean isToday = selected.equals(today);
        for (int h = TimeRules.OPEN_HOUR; h < TimeRules.CLOSE_HOUR; h++) {
            TextView t = new TextView(requireContext());
            t.setTextAppearance(R.style.TextAppearance_DatSan_LabelSmall);
            boolean current = isToday && now.getHour() == h;
            t.setText(DateText.hour(h));
            t.setTextColor(color(current ? R.color.ds_accent_strong : R.color.ds_text_tertiary));
            if (current) t.setTypeface(t.getTypeface(), Typeface.BOLD);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            t.setPadding(0, dp(4), 0, 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, row());
            if (h > TimeRules.OPEN_HOUR) lp.topMargin = gap();
            hourColumn.addView(t, lp);
        }
    }

    private LinearLayout buildColumn(Court c, List<Booking> bookings, Map<Long, String> names, int colW,
                                     LocalDateTime now) {
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        boolean first = true;
        for (ScheduleGrid.Segment s : ScheduleGrid.column(bookings, TimeRules.OPEN_HOUR, TimeRules.CLOSE_HOUR)) {
            int hours = s.end - s.start;
            View cell = s.booking == null ? emptyCell(s.start, now)
                    : bookingCell(c, s, names.get(s.booking.id), now);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    hours * row() + (hours - 1) * gap());
            if (!first) lp.topMargin = gap();
            first = false;
            col.addView(cell, lp);
        }
        return col;
    }

    private View emptyCell(int hour, LocalDateTime now) {
        View v = new View(requireContext());
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), color(R.color.ds_slot_border), dp(5), dp(4));
        v.setBackground(bg);
        // Giờ đã qua mờ đi để mắt dồn vào phần còn lại của ngày.
        if (TimeRules.isSlotPast(selected, hour, now)) v.setAlpha(0.45f);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    private View bookingCell(Court c, ScheduleGrid.Segment s, String fullName, LocalDateTime now) {
        Booking b = s.booking;
        @ColorRes int bgRes;
        @ColorRes int fgRes;
        @StringRes int label;
        switch (ScheduleGrid.status(b, now)) {
            case ARRIVED:
                bgRes = R.color.ds_ok_bg;
                fgRes = R.color.ds_ok_fg;
                label = R.string.sched_arrived;
                break;
            case ABSENT:
                bgRes = R.color.ds_bad_bg;
                fgRes = R.color.ds_bad_fg;
                label = R.string.sched_absent;
                break;
            default:
                bgRes = R.color.ds_wait_bg;
                fgRes = R.color.ds_wait_fg;
                label = R.string.sched_waiting;
        }
        int fg = color(fgRes);
        Context ctx = requireContext();
        LinearLayout cell = new LinearLayout(ctx);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_VERTICAL);
        cell.setPadding(dp(10), dp(6), dp(8), dp(6));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(color(bgRes));
        cell.setBackground(bg);
        TypedValue tv = new TypedValue();
        ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        cell.setForeground(ContextCompat.getDrawable(ctx, tv.resourceId));
        cell.setClipToOutline(true);

        String name = ScheduleGrid.givenName(fullName);
        cell.addView(line(name, R.style.TextAppearance_DatSan_LabelLarge, fg));
        if (s.end - s.start >= 2) {
            cell.addView(line(DateText.hourRange(b.startHour, b.endHour), R.style.TextAppearance_DatSan_BodySmall, fg));
        }
        TextView st = line(getString(label), R.style.TextAppearance_DatSan_LabelSmall, fg);
        st.setAlpha(0.8f);
        cell.addView(st);

        cell.setContentDescription(getString(R.string.sched_cell_desc, c.name,
                DateText.hourRange(b.startHour, b.endHour), fullName, getString(label)));
        cell.setOnClickListener(x -> {
            if (getChildFragmentManager().findFragmentByTag(BookingDetailSheet.TAG) == null) {
                BookingDetailSheet.newInstance(b.id).show(getChildFragmentManager(), BookingDetailSheet.TAG);
            }
        });
        return cell;
    }

    private TextView line(String text, int appearance, int color) {
        TextView t = new TextView(requireContext());
        t.setTextAppearance(appearance);
        t.setTextColor(color);
        t.setText(text);
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private int color(@ColorRes int res) {
        return ContextCompat.getColor(requireContext(), res);
    }

    private int row() {
        return getResources().getDimensionPixelSize(R.dimen.sched_row);
    }

    private int gap() {
        return getResources().getDimensionPixelSize(R.dimen.sched_gap);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
