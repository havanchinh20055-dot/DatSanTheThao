package vn.edu.hau.sporthub.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.time.LocalDateTime;
import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.ActivityLog;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.FragmentAdminOverviewBinding;
import vn.edu.hau.sporthub.databinding.ItemActivityBinding;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.ui.owner.OwnerStats;
import vn.edu.hau.sporthub.util.MoneyFormat;

/** Tab Tổng quan: 4 thẻ số liệu, doanh thu 7 ngày (cột hôm nay màu nhấn), 5 hoạt động mới nhất. */
public class AdminOverviewFragment extends Fragment {
    private FragmentAdminOverviewBinding binding;
    private AdminViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminOverviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);
        // Bấm "Chủ sân chờ duyệt": sang tab Duyệt, lọc sẵn Chờ duyệt
        binding.statPendingCard.setOnClickListener(v -> {
            viewModel.setApprovalFilter(OwnerStatus.PENDING);
            ((AdminActivity) requireActivity()).openTab(R.id.adminApprovalsFragment);
        });
        binding.error.setAction(R.string.action_retry, v -> viewModel.retry());
        viewModel.users().observe(getViewLifecycleOwner(), this::renderState);
        viewModel.overview().observe(getViewLifecycleOwner(), this::renderOverview);
        viewModel.activities().observe(getViewLifecycleOwner(), this::renderActivities);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refresh();
    }

    private void renderState(UiState<List<User>> s) {
        binding.loading.setVisibility(s.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        binding.error.setVisibility(s.status == UiState.Status.ERROR ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(s.status == UiState.Status.SUCCESS ? View.VISIBLE : View.GONE);
        if (s.status == UiState.Status.ERROR) {
            binding.error.set(R.drawable.ic_error_outline, R.string.list_error_title, s.messageRes);
        }
    }

    private void renderOverview(@Nullable AdminOverview o) {
        if (o == null) {
            return;
        }
        binding.statUsersValue.setText(String.valueOf(o.users));
        binding.statPendingValue.setText(String.valueOf(o.pendingOwners));
        binding.statCourtsValue.setText(String.valueOf(o.visibleCourts));
        binding.statTodayValue.setText(String.valueOf(o.bookingsToday));
        // Có hồ sơ chờ duyệt: viền và số màu vàng để Admin chú ý
        boolean hot = o.pendingOwners > 0;
        int stroke = getResources().getDimensionPixelSize(R.dimen.admin_hot_stroke);
        binding.statPendingCard.setStrokeColor(ContextCompat.getColor(requireContext(),
                hot ? R.color.sh_wait_fg : R.color.sh_card_stroke));
        binding.statPendingCard.setStrokeWidth(hot ? stroke : getResources().getDimensionPixelSize(R.dimen.card_stroke));
        binding.statPendingValue.setTextColor(ContextCompat.getColor(requireContext(),
                hot ? R.color.sh_wait_fg : R.color.sh_text));

        OwnerStats w = o.week;
        binding.revenueValue.setText(MoneyFormat.full(w.totalRevenue));
        String[] names = getResources().getStringArray(R.array.weekdays_short);
        String[] labels = new String[OwnerStats.DAYS];
        for (int i = 0; i < OwnerStats.DAYS; i++) {
            labels[i] = names[w.days[i].getDayOfWeek().getValue() - 1];
        }
        int today = OwnerStats.DAYS - 1;
        binding.chart.setData(w.revenue, labels, today, today, MoneyFormat::compact);
    }

    private void renderActivities(UiState<List<ActivityLog>> s) {
        binding.activityList.removeAllViews();
        List<ActivityLog> list = s.data;
        boolean empty = s.status != UiState.Status.LOADING && (list == null || list.isEmpty());
        binding.activityEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.activityEmpty.setText(s.status == UiState.Status.ERROR ? s.messageRes : R.string.admin_activity_empty);
        if (list == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LayoutInflater inflater = getLayoutInflater();
        for (ActivityLog a : list) {
            ItemActivityBinding row = ItemActivityBinding.inflate(inflater, binding.activityList, true);
            row.text.setText(ActivityText.line(requireContext(), a));
            row.time.setText(ActivityText.when(requireContext(), a.createdAt, now));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
