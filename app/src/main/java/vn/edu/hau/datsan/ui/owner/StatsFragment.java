package vn.edu.hau.datsan.ui.owner;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.tabs.TabLayout;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.CourtRevenue;
import vn.edu.hau.datsan.data.repo.StatsRepository;
import vn.edu.hau.datsan.stats.DateRange;
import vn.edu.hau.datsan.stats.StatsFormat;
import vn.edu.hau.datsan.stats.StatsPeriod;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.RevenueBarChartView;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.MoneyFormat;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Thống kê doanh thu: 7 ngày / Tháng / Năm, so với kỳ trước, biểu đồ cột, sân đắt khách, lấp đầy và vắng mặt. */
public class StatsFragment extends Fragment {
    private static final String STATE_KIND = "kind";
    private static final String[] MEDALS = {"🥇", "🥈", "🥉"};

    private long ownerId;
    private StatsPeriod.Kind kind = StatsPeriod.Kind.MONTH;
    private RevenueBarChartView chart;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        ownerId = new SessionManager(requireContext()).userId();
        if (state != null) kind = StatsPeriod.Kind.valueOf(state.getString(STATE_KIND, kind.name()));
        // Đệm ở chính view cuộn để nội dung bị cắt dưới thanh trạng thái, không chạy đè lên đồng hồ.
        EdgeInsets.padSystemBars(v, true, false);
        chart = v.findViewById(R.id.chart);
        TabLayout tabs = v.findViewById(R.id.periodTabs);
        TabLayout.Tab initial = tabs.getTabAt(kind.ordinal());
        if (initial != null) initial.select();
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                kind = StatsPeriod.Kind.values()[tab.getPosition()];
                reload();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(STATE_KIND, kind.name());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) reload();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden && getView() != null) reload();
    }

    private void reload() {
        View v = requireView();
        StatsRepository stats = ServiceLocator.stats();
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        DateRange cur = StatsPeriod.current(kind, today);
        DateRange prev = StatsPeriod.previous(kind, today);

        long total = stats.revenue(ownerId, cur);
        Integer change = StatsPeriod.percentChange(total, stats.revenue(ownerId, prev));
        String title = StatsFormat.title(kind, today);
        String money = MoneyFormat.full(total);
        String pct = StatsFormat.percent(change);
        String caption = StatsFormat.comparedTo(kind, today);
        ((TextView) v.findViewById(R.id.period)).setText(title);
        ((TextView) v.findViewById(R.id.total)).setText(money);
        TextView delta = v.findViewById(R.id.delta);
        delta.setText(pct);
        int bg = change == null || change == 0 ? R.color.ds_chip_bg : change > 0 ? R.color.ds_ok_bg : R.color.ds_bad_bg;
        int fg = change == null || change == 0 ? R.color.ds_text_secondary : change > 0 ? R.color.ds_ok_fg : R.color.ds_bad_fg;
        delta.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), bg));
        delta.setTextColor(ContextCompat.getColor(requireContext(), fg));
        ((TextView) v.findViewById(R.id.deltaCaption)).setText(caption);
        v.findViewById(R.id.totalBox).setContentDescription(
                getString(R.string.stats_total_desc, title, money, pct, caption));

        long[] series = stats.revenueSeries(ownerId, kind, today);
        String[] labels = StatsFormat.labels(kind, today);
        int top = StatsFormat.highlight(series);
        chart.setData(series, labels, top);
        chart.setContentDescription(top < 0 ? getString(R.string.stats_chart_empty_desc, title)
                : getString(R.string.stats_chart_desc, title, axisName(top, today), MoneyFormat.full(series[top])));

        bindRanking(v.findViewById(R.id.ranking), stats.ranking(ownerId, cur));

        double occ = stats.occupancy(ownerId, cur);
        double abs = stats.absenceRate(ownerId, cur, now);
        bindRate(v, R.id.occupancy, R.id.occupancyBar, R.id.occupancyBox, occ, R.string.stats_occupancy_desc);
        bindRate(v, R.id.absence, R.id.absenceBar, R.id.absenceBox, abs, R.string.stats_absence_desc);
    }

    /** Tên đầy đủ của cột cho trình đọc màn hình (nhãn trục tháng bị lược bớt). */
    private String axisName(int i, LocalDate today) {
        switch (kind) {
            case WEEK:
                return DateText.relative(today.minusDays(6 - i), today);
            case MONTH:
                return DateText.relative(today.withDayOfMonth(i + 1), today);
            default:
                return "tháng " + (i + 1);
        }
    }

    private void bindRate(View v, int textId, int barId, int boxId, double rate, int descRes) {
        String text = StatsFormat.rate(rate);
        ((TextView) v.findViewById(textId)).setText(text);
        LinearProgressIndicator bar = v.findViewById(barId);
        bar.setProgressCompat((int) Math.round(rate * 100), true);
        v.findViewById(boxId).setContentDescription(getString(descRes, text));
    }

    private void bindRanking(LinearLayout box, List<CourtRevenue> list) {
        box.removeAllViews();
        if (list.isEmpty() || list.get(0).revenue <= 0) {
            TextView t = new TextView(requireContext());
            t.setTextAppearance(R.style.TextAppearance_DatSan_BodyMedium);
            t.setTextColor(ContextCompat.getColor(requireContext(), R.color.ds_text_secondary));
            t.setText(R.string.stats_no_revenue);
            int p = Math.round(16 * getResources().getDisplayMetrics().density);
            t.setPadding(p, p, p, p);
            box.addView(t);
            return;
        }
        LayoutInflater inf = LayoutInflater.from(requireContext());
        long best = list.get(0).revenue;
        int place = 0;
        for (CourtRevenue r : list) {
            if (r.revenue <= 0) continue;
            View row = inf.inflate(R.layout.item_rank, box, false);
            String name = r.deleted ? getString(R.string.sched_court_deleted, r.courtName) : r.courtName;
            ((TextView) row.findViewById(R.id.place)).setText(place < MEDALS.length ? MEDALS[place]
                    : String.valueOf(place + 1));
            TextView nameView = row.findViewById(R.id.name);
            nameView.setText(name);
            if (r.deleted) nameView.setTextColor(ContextCompat.getColor(requireContext(), R.color.ds_text_tertiary));
            ((TextView) row.findViewById(R.id.amount)).setText(MoneyFormat.compact(r.revenue));
            LinearProgressIndicator bar = row.findViewById(R.id.bar);
            bar.setProgressCompat((int) Math.round(r.revenue * 100.0 / best), false);
            row.setContentDescription(getString(R.string.stats_rank_desc, place + 1, name, MoneyFormat.full(r.revenue)));
            box.addView(row);
            place++;
        }
    }
}
