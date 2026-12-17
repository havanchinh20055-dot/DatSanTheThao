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
import androidx.recyclerview.widget.LinearLayoutManager;

import java.time.LocalDate;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.FragmentTodayScheduleBinding;
import vn.edu.hau.sporthub.ui.common.MinuteTicker;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.DateText;

/** Tab "Hôm nay" của chủ sân (Kế hoạch màn 10). */
public class TodayScheduleFragment extends Fragment {
    /** Để màn mở lâu vẫn đúng giờ: mỗi phút tính lại (lượt vừa kết thúc, qua ngày mới). */
    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            viewModel.refreshNow();
            ticker.postDelayed(this, MinuteTicker.PERIOD_MS);
        }
    };
    private FragmentTodayScheduleBinding binding;
    private TodayScheduleViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTodayScheduleBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TodayScheduleViewModel.class);
        TodayScheduleAdapter adapter = new TodayScheduleAdapter();
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        viewModel.screen().observe(getViewLifecycleOwner(), s -> render(s, adapter));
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

    private void render(UiState<TodayScheduleViewModel.Screen> state, TodayScheduleAdapter adapter) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            adapter.submitList(null);
            binding.summary.setVisibility(View.GONE);
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        if (state.status != UiState.Status.SUCCESS || state.data == null) {
            binding.empty.setVisibility(View.GONE);
            return;
        }
        TodayScheduleViewModel.Screen s = state.data;
        binding.date.setText(fullDate(s.date));
        binding.summary.setVisibility(View.VISIBLE);
        binding.totalCount.setText(String.valueOf(s.total));
        binding.checkedInCount.setText(String.valueOf(s.checkedIn));
        adapter.submitList(s.rows);
        boolean empty = s.rows.isEmpty();
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            binding.empty.set(R.drawable.ic_calendar, R.string.today_empty_title, R.string.today_empty_body);
            binding.empty.setAction(0, null);
        }
    }

    /** "Thứ Sáu, 18/12/2026". */
    private String fullDate(LocalDate d) {
        String[] names = getResources().getStringArray(R.array.weekdays_long);
        return getString(R.string.date_full, names[d.getDayOfWeek().getValue() - 1], DateText.dayMonthYear(d));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
