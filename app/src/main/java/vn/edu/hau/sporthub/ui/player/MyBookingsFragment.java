package vn.edu.hau.sporthub.ui.player;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.databinding.FragmentMyBookingsBinding;
import vn.edu.hau.sporthub.ui.common.ListMotion;
import vn.edu.hau.sporthub.ui.common.SafeNav;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Tab "Lịch của tôi" của người chơi (Kế hoạch màn 6). */
public class MyBookingsFragment extends Fragment {
    private FragmentMyBookingsBinding binding;
    private MyBookingsViewModel viewModel;
    private BookingAdapter adapter;
    private ListMotion motion;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMyBookingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MyBookingsViewModel.class);
        adapter = new BookingAdapter(this::openDetail, this::confirmCancel,
                () -> SafeNav.navigate(this, R.id.myBookingsFragment, R.id.toScan, null));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        motion = new ListMotion(binding.list);

        TabLayout tabs = binding.tabs;
        tabs.selectTab(tabs.getTabAt(viewModel.tab().getValue()));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                motion.replayNext(); // đổi tab: các thẻ của tab mới hiện lần lượt
                viewModel.selectTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        viewModel.rows().observe(getViewLifecycleOwner(), this::render);
        viewModel.cancelState().observe(getViewLifecycleOwner(), this::renderCancel);
        viewModel.counts().observe(getViewLifecycleOwner(), this::renderCounts);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshNow();
    }

    private void render(UiState<List<BookingAdapter.Row>> state) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            adapter.submitList(null);
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        if (state.status != UiState.Status.SUCCESS) {
            binding.empty.setVisibility(View.GONE);
            return;
        }
        motion.submit(adapter, state.data);
        boolean empty = state.data == null || state.data.isEmpty();
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (!empty) {
            return;
        }
        if (viewModel.tab().getValue() == MyBookingsViewModel.TAB_UPCOMING) {
            binding.empty.set(R.drawable.ic_calendar, R.string.bookings_empty_upcoming_title,
                    R.string.bookings_empty_upcoming_body);
            binding.empty.setAction(R.string.bookings_find_court, v -> selectBottomTab(R.id.playerHomeFragment));
        } else {
            binding.empty.set(R.drawable.ic_calendar, R.string.bookings_empty_past_title,
                    R.string.bookings_empty_past_body);
            binding.empty.setAction(0, null);
        }
    }

    private void openDetail(Booking b) {
        Bundle args = new Bundle();
        args.putString(BookingDetailFragment.ARG_BOOKING_ID, b.id);
        SafeNav.navigate(this, R.id.myBookingsFragment, R.id.toBookingDetail, args);
    }

    /** "Sắp tới (2)": chỉ ghi số khi tab có lượt. */
    private void renderCounts(@Nullable int[] n) {
        int[] labels = {R.string.bookings_tab_upcoming, R.string.bookings_tab_past};
        for (int i = 0; i < labels.length; i++) {
            TabLayout.Tab t = binding.tabs.getTabAt(i);
            if (t != null) {
                t.setText(n == null || n[i] == 0 ? getString(labels[i])
                        : getString(R.string.bookings_tab_count, getString(labels[i]), n[i]));
            }
        }
    }

    private void confirmCancel(Booking b) {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.booking_cancel_confirm)
                .setNegativeButton(R.string.action_keep, null)
                .setPositiveButton(R.string.booking_cancel, (d, w) -> viewModel.cancel(b))
                .show();
    }

    private void renderCancel(@Nullable UiState<Integer> state) {
        if (state == null || state.status == UiState.Status.LOADING) {
            return;
        }
        int message = state.status == UiState.Status.SUCCESS ? state.data : state.messageRes;
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).setAnchorView(R.id.bottomNav).show();
        viewModel.cancelShown();
    }

    private void selectBottomTab(int itemId) {
        BottomNavigationView bar = requireActivity().findViewById(R.id.bottomNav);
        if (bar != null) {
            bar.setSelectedItemId(itemId);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
