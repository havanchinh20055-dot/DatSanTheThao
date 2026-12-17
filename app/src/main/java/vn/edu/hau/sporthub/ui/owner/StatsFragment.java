package vn.edu.hau.sporthub.ui.owner;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.tabs.TabLayout;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.FragmentStatsBinding;
import vn.edu.hau.sporthub.ui.common.MinuteTicker;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ChartScale;
import vn.edu.hau.sporthub.util.MoneyFormat;

/** Tab "Thống kê" của chủ sân (Kế hoạch màn 11): doanh thu, lượt đặt, tỉ lệ check-in 7 ngày gần nhất. */
public class StatsFragment extends Fragment {
    /** Để màn mở lâu vẫn đúng giờ: mỗi phút tính lại (lượt vừa kết thúc, qua ngày mới). */
    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            viewModel.refreshNow();
            ticker.postDelayed(this, MinuteTicker.PERIOD_MS);
        }
    };
    private FragmentStatsBinding binding;
    private StatsViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(StatsViewModel.class);
        TabLayout tabs = binding.chartTabs;
        tabs.selectTab(tabs.getTabAt(viewModel.chart().getValue()));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.selectChart(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        viewModel.stats().observe(getViewLifecycleOwner(), s -> render());
        viewModel.chart().observe(getViewLifecycleOwner(), c -> render());
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshNow();
        ticker.postDelayed(tick, MinuteTicker.PERIOD_MS);
    }

    @Override
    public void onPause() {
        super.onPause();
        ticker.removeCallbacks(tick);
    }

    private void render() {
        UiState<OwnerStats> state = viewModel.stats().getValue();
        if (state == null) {
            return;
        }
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(state.status == UiState.Status.SUCCESS ? View.VISIBLE : View.GONE);
        binding.error.setVisibility(state.status == UiState.Status.ERROR ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            binding.error.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.error.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        if (state.status != UiState.Status.SUCCESS || state.data == null) {
            return;
        }
        OwnerStats s = state.data;
        binding.revenueValue.setText(MoneyFormat.full(s.totalRevenue));
        binding.bookingsValue.setText(String.valueOf(s.totalBookings));
        int ended = s.checkedIn + s.noShow;
        binding.rateValue.setText(s.ratePercent < 0 ? getString(R.string.stats_rate_none)
                : getString(R.string.stats_percent, s.ratePercent));
        binding.rateDetail.setVisibility(ended == 0 ? View.GONE : View.VISIBLE);
        binding.rateDetail.setText(getResources().getQuantityString(R.plurals.stats_rate_detail, ended, s.checkedIn, ended));

        boolean empty = s.totalBookings == 0;
        binding.chart.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.chartEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        boolean revenue = viewModel.chart().getValue() == StatsViewModel.CHART_REVENUE;
        binding.chartHint.setVisibility(revenue && !empty ? View.VISIBLE : View.GONE);
        if (empty) {
            binding.chartEmpty.set(R.drawable.ic_bar_chart, R.string.stats_empty, 0);
            binding.chartEmpty.setAction(0, null);
            return;
        }
        long[] values = new long[OwnerStats.DAYS];
        for (int i = 0; i < OwnerStats.DAYS; i++) {
            values[i] = revenue ? s.revenue[i] : s.bookings[i];
        }
        String[] names = getResources().getStringArray(R.array.weekdays_short);
        String[] labels = new String[OwnerStats.DAYS];
        for (int i = 0; i < OwnerStats.DAYS; i++) {
            labels[i] = names[s.days[i].getDayOfWeek().getValue() - 1];
        }
        binding.chart.setData(values, labels, ChartScale.highlight(values), OwnerStats.DAYS - 1,
                revenue ? MoneyFormat::compact : String::valueOf);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
