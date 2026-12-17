package vn.edu.hau.sporthub.ui.player;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.FragmentBookingConfirmBinding;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Xác nhận đặt sân (Kế hoạch màn 5). Đặt xong quay về chi tiết sân, nơi hiện "Đã đặt sân" + "Xem lịch". */
public class BookingConfirmFragment extends Fragment {
    /** Trùng tên argument trong player_nav_graph.xml. */
    static final String ARG_COURT_ID = "courtId";
    static final String ARG_DATE = "date";
    static final String ARG_START = "startMinute";
    static final String ARG_END = "endMinute";

    private FragmentBookingConfirmBinding binding;
    private BookingConfirmViewModel viewModel;
    private AlertDialog blockedDialog;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBookingConfirmBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padAll(binding.getRoot());
        binding.backButton.setOnClickListener(v -> goBack());
        Bundle args = requireArguments();
        viewModel = new ViewModelProvider(this).get(BookingConfirmViewModel.class);
        viewModel.start(args.getString(ARG_COURT_ID, ""), args.getString(ARG_DATE, ""),
                args.getInt(ARG_START), args.getInt(ARG_END));
        binding.confirmButton.setOnClickListener(v -> viewModel.confirm());
        viewModel.court().observe(getViewLifecycleOwner(), this::renderCourt);
        viewModel.result().observe(getViewLifecycleOwner(), this::renderResult);
        viewModel.blocked().observe(getViewLifecycleOwner(), this::renderBlocked);
    }

    private void renderCourt(UiState<Court> state) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        Court c = state.status == UiState.Status.SUCCESS ? state.data : null;
        binding.content.setVisibility(c != null ? View.VISIBLE : View.GONE);
        binding.confirmButton.setVisibility(c != null ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        if (state.status == UiState.Status.SUCCESS && c == null) {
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
        binding.name.setText(c.name);
        String sportLabel = sport == null ? "" : getString(sport.labelRes);
        binding.meta.setText(getString(R.string.court_meta, sportLabel, c.address));
        int start = viewModel.startMinute();
        int end = viewModel.endMinute();
        String[] weekdays = getResources().getStringArray(R.array.weekdays_long);
        binding.date.setText(getString(R.string.date_full,
                weekdays[viewModel.date().getDayOfWeek().getValue() - 1], DateText.dayMonthYear(viewModel.date())));
        binding.time.setText(getString(R.string.court_hours_range,
                TimeUtils.formatMinute(start), TimeUtils.formatMinute(end)));
        binding.duration.setText(DurationText.format(requireContext(), end - start));
        binding.price.setText(getString(R.string.court_price_per_hour, MoneyFormat.full(c.pricePerHour)));
        binding.total.setText(MoneyFormat.full(BookingConfirmViewModel.total(c, start, end)));
        UiState<Boolean> r = viewModel.result().getValue();
        binding.confirmButton.setEnabled(r == null || r.status != UiState.Status.LOADING);
    }

    private void renderResult(@Nullable UiState<Boolean> state) {
        boolean busy = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.confirmButton, busy);
        if (state == null || busy) {
            return;
        }
        viewModel.consumed();
        if (state.status == UiState.Status.SUCCESS) {
            NavController nav = NavHostFragment.findNavController(this);
            NavBackStackEntry previous = nav.getPreviousBackStackEntry();
            if (previous != null) {
                previous.getSavedStateHandle().set(CourtDetailFragment.KEY_BOOKED, true);
            }
            nav.navigateUp();
            return;
        }
        Snackbar.make(binding.getRoot(), state.messageRes, Snackbar.LENGTH_LONG).show();
    }

    /** Không thể đặt khoảng giờ này nữa: báo rõ rồi quay lại lưới giờ để chọn khác. */
    private void renderBlocked(@Nullable Integer messageRes) {
        if (messageRes == null || blockedDialog != null) {
            return;
        }
        blockedDialog = new MaterialAlertDialogBuilder(requireContext())
                .setMessage(messageRes)
                .setCancelable(false)
                .setPositiveButton(R.string.action_ok, (d, w) -> {
                    viewModel.blockedShown();
                    goBack();
                })
                .show();
    }

    private void goBack() {
        NavHostFragment.findNavController(this).navigateUp();
    }

    @Override
    public void onDestroyView() {
        // Xoay màn hình: đóng hộp thoại cũ; LiveData blocked vẫn còn nên view mới hiện lại hộp thoại.
        if (blockedDialog != null) {
            blockedDialog.dismiss();
            blockedDialog = null;
        }
        super.onDestroyView();
        binding = null;
    }
}
