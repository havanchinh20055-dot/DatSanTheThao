package vn.edu.hau.sporthub.ui.player;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.FragmentCourtDetailBinding;
import vn.edu.hau.sporthub.ui.common.SafeNav;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Chi tiết sân cho người chơi: thông tin sân, chọn ngày, chọn khung giờ trên lưới realtime rồi sang xác nhận. */
public class CourtDetailFragment extends Fragment {
    /** Trùng tên argument trong player_nav_graph.xml. */
    static final String ARG_COURT_ID = "courtId";
    /** Khóa SavedStateHandle: màn xác nhận đặt true vào đây trước khi quay lại, để hiện "Đã đặt sân". */
    public static final String KEY_BOOKED = "booked";
    private static final int GRID_COLUMNS = 4;

    private FragmentCourtDetailBinding binding;
    private CourtDetailViewModel viewModel;
    private DayStripAdapter dayAdapter;
    private SlotAdapter slotAdapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCourtDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padBottom(binding.getRoot());
        binding.backButton.setOnClickListener(v -> goBack());
        viewModel = new ViewModelProvider(this).get(CourtDetailViewModel.class);
        viewModel.start(requireArguments().getString(ARG_COURT_ID, ""));

        dayAdapter = new DayStripAdapter(i -> viewModel.selectDay(i));
        binding.days.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.days.setAdapter(dayAdapter);
        slotAdapter = new SlotAdapter(m -> viewModel.toggle(m));
        binding.slots.setLayoutManager(new GridLayoutManager(requireContext(), GRID_COLUMNS));
        binding.slots.setItemAnimator(null); // đổi màu ô ngay, không nhấp nháy
        binding.slots.setAdapter(slotAdapter);
        binding.slotsRetry.setOnClickListener(v -> viewModel.retrySlots());
        binding.continueButton.setOnClickListener(v -> openConfirm());

        viewModel.court().observe(getViewLifecycleOwner(), this::render);
        viewModel.days().observe(getViewLifecycleOwner(), d -> renderDays());
        viewModel.dayIndex().observe(getViewLifecycleOwner(), i -> renderDays());
        viewModel.grid().observe(getViewLifecycleOwner(), this::renderGrid);
        viewModel.selection().observe(getViewLifecycleOwner(), this::renderSelection);
        viewModel.message().observe(getViewLifecycleOwner(), res -> {
            if (res != null && res != 0) {
                Snackbar.make(binding.getRoot(), res, Snackbar.LENGTH_LONG).show();
                viewModel.messageShown();
            }
        });
        observeBooked();
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshNow();
    }

    private void render(UiState<Court> state) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        Court c = state.status == UiState.Status.SUCCESS ? state.data : null;
        binding.content.setVisibility(c != null ? View.VISIBLE : View.GONE);
        if (c == null) {
            binding.selectionBar.setVisibility(View.GONE);
        }
        if (state.status == UiState.Status.ERROR) {
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        if (state.status == UiState.Status.SUCCESS && c == null) { // sân đã bị xóa mềm hoặc không tồn tại
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_event_busy, R.string.court_gone_title, R.string.court_gone_body);
            binding.empty.setAction(R.string.action_back, v -> goBack());
            return;
        }
        binding.empty.setVisibility(View.GONE);
        if (c != null) {
            show(c);
        }
    }

    private void show(Court c) {
        Sport sport = c.sportEnum();
        binding.cover.setSport(sport);
        binding.cover.setImageUrl(c.imageUrl);
        binding.sport.setVisibility(sport == null ? View.GONE : View.VISIBLE);
        if (sport != null) {
            binding.sport.setText(sport.labelRes);
        }
        binding.name.setText(c.name);
        binding.address.setText(c.address);
        binding.price.setText(getString(R.string.court_price_per_hour, MoneyFormat.full(c.pricePerHour)));
        binding.hours.setText(getString(R.string.court_open_hours,
                TimeUtils.formatMinute(c.openMinute), TimeUtils.formatMinute(c.closeMinute)));
    }

    private void renderDays() {
        if (viewModel.days().getValue() == null) {
            return;
        }
        int index = viewModel.dayIndex().getValue();
        dayAdapter.submit(viewModel.days().getValue(), viewModel.today(), index);
        binding.days.scrollToPosition(index);
    }

    private void renderGrid(UiState<List<SlotAdapter.Cell>> state) {
        binding.slotsLoading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        boolean error = state.status == UiState.Status.ERROR;
        boolean closed = state.status == UiState.Status.SUCCESS && allPast(state.data);
        binding.slots.setVisibility(state.status == UiState.Status.SUCCESS && !closed ? View.VISIBLE : View.GONE);
        binding.slotsMessageBox.setVisibility(error || closed ? View.VISIBLE : View.GONE);
        binding.slotsRetry.setVisibility(error ? View.VISIBLE : View.GONE);
        if (error) {
            binding.slotsMessage.setText(state.messageRes);
        } else if (closed) {
            binding.slotsMessage.setText(R.string.slot_none_today);
        }
        if (state.status == UiState.Status.SUCCESS) {
            slotAdapter.submitList(state.data);
        }
    }

    /** Không còn ô nào đặt được hay đang chọn (hôm nay đã quá giờ đóng cửa). */
    private static boolean allPast(List<SlotAdapter.Cell> cells) {
        for (SlotAdapter.Cell c : cells) {
            if (c.state != SlotPlanner.State.PAST) {
                return false;
            }
        }
        return true;
    }

    private void renderSelection(@Nullable CourtDetailViewModel.Selection s) {
        binding.selectionBar.setVisibility(s == null ? View.GONE : View.VISIBLE);
        if (s == null) {
            return;
        }
        String range = getString(R.string.court_hours_range, TimeUtils.formatMinute(s.start), TimeUtils.formatMinute(s.end));
        binding.selectionText.setText(getString(R.string.slot_selection_summary, range,
                DurationText.format(requireContext(), s.end - s.start)));
        binding.selectionTotal.setText(MoneyFormat.full(s.total));
        binding.selectionHint.setVisibility(s.canContinue ? View.GONE : View.VISIBLE);
        binding.continueButton.setEnabled(s.canContinue);
    }

    private void openConfirm() {
        CourtDetailViewModel.Selection s = viewModel.selection().getValue();
        if (s == null || !s.canContinue) {
            return;
        }
        viewModel.handOff();
        Bundle args = new Bundle();
        args.putString(BookingConfirmFragment.ARG_COURT_ID, viewModel.courtId());
        args.putString(BookingConfirmFragment.ARG_DATE, DateText.iso(viewModel.selectedDay()));
        args.putInt(BookingConfirmFragment.ARG_START, s.start);
        args.putInt(BookingConfirmFragment.ARG_END, s.end);
        SafeNav.navigate(this, R.id.courtDetailFragment, R.id.toBookingConfirm, args);
    }

    /** Màn xác nhận đặt xong thì quay về đây với KEY_BOOKED = true. */
    private void observeBooked() {
        NavBackStackEntry entry = NavHostFragment.findNavController(this).getBackStackEntry(R.id.courtDetailFragment);
        SavedStateHandle handle = entry.getSavedStateHandle();
        handle.<Boolean>getLiveData(KEY_BOOKED, false).observe(getViewLifecycleOwner(), booked -> {
            if (Boolean.TRUE.equals(booked)) {
                handle.set(KEY_BOOKED, false);
                Snackbar.make(binding.getRoot(), R.string.booked_done, Snackbar.LENGTH_LONG)
                        .setAction(R.string.action_view_bookings, v -> openMyBookings())
                        .show();
            }
        });
    }

    private void openMyBookings() {
        BottomNavigationView bar = requireActivity().findViewById(R.id.bottomNav);
        if (bar != null) {
            bar.setSelectedItemId(R.id.myBookingsFragment);
        }
    }

    private void goBack() {
        NavHostFragment.findNavController(this).navigateUp();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
