package vn.edu.hau.sporthub.ui.player;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.databinding.FragmentBookingDetailBinding;
import vn.edu.hau.sporthub.ui.common.CheckInText;
import vn.edu.hau.sporthub.ui.common.SafeNav;
import vn.edu.hau.sporthub.ui.common.StatusPill;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.CheckInCode;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/**
 * Chi tiết một lượt đặt: bấm vào thẻ ở Lịch của tôi để xem ngày giờ, địa điểm, tổng tiền và mã check-in.
 * Luồng check-in bằng mã: ở đây bấm Sao chép → bấm Check-in (mở màn quét) → Nhập mã check-in → dán.
 */
public class BookingDetailFragment extends Fragment {
    /** Trùng tên argument trong player_nav_graph.xml. */
    static final String ARG_BOOKING_ID = "bookingId";

    private FragmentBookingDetailBinding binding;
    private BookingDetailViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBookingDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padBottom(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(BookingDetailViewModel.class);
        viewModel.start(requireArguments().getString(ARG_BOOKING_ID, ""));

        binding.backButton.setOnClickListener(v -> goBack());
        binding.checkInButton.setOnClickListener(v ->
                SafeNav.navigate(this, R.id.bookingDetailFragment, R.id.toScan, null));
        binding.cancelButton.setOnClickListener(v -> confirmCancel());
        binding.copyButton.setOnClickListener(v -> copyCode());

        viewModel.booking().observe(getViewLifecycleOwner(), this::render);
        viewModel.court().observe(getViewLifecycleOwner(), this::renderCourt);
        viewModel.cancelState().observe(getViewLifecycleOwner(), this::renderCancel);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshNow();
    }

    private void render(UiState<Booking> state) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        Booking b = state.status == UiState.Status.SUCCESS ? state.data : null;
        binding.content.setVisibility(b != null ? View.VISIBLE : View.GONE);
        if (b == null) {
            binding.actions.setVisibility(View.GONE);
        }
        if (state.status == UiState.Status.ERROR) {
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        if (state.status == UiState.Status.SUCCESS && b == null) {
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_event_busy, R.string.booking_gone_title, R.string.booking_gone_body);
            binding.empty.setAction(R.string.action_back, v -> goBack());
            return;
        }
        binding.empty.setVisibility(View.GONE);
        if (b != null) {
            show(b);
        }
    }

    private void show(Booking b) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalDate day = b.localDate();
        Booking.Display display = b.display(now);

        binding.name.setText(b.courtName);
        StatusPill.bind(binding.status, display);
        String[] weekdays = getResources().getStringArray(R.array.weekdays_long);
        binding.date.setText(getString(R.string.date_full, weekdays[day.getDayOfWeek().getValue() - 1],
                DateText.dayMonthYear(day)));
        String range = getString(R.string.court_hours_range,
                TimeUtils.formatMinute(b.startMinute), TimeUtils.formatMinute(b.endMinute));
        binding.time.setText(getString(R.string.slot_selection_summary, range,
                DurationText.format(requireContext(), b.endMinute - b.startMinute)));
        binding.total.setText(MoneyFormat.full(b.totalPrice));

        // Giờ check-in: chỉ hiện giờ (ngày đã có ở dòng trên). Check-in thật luôn rơi vào đúng ngày chơi; dữ liệu
        // mẫu tạo sau (giờ check-in là lúc tạo) thì lệch ngày, khi đó ẩn dòng này thay vì hiện một mốc vô lý.
        LocalDateTime at = b.checkedInAt == null ? null
                : LocalDateTime.ofInstant(b.checkedInAt.toInstant(), ZoneId.systemDefault());
        boolean checkedIn = display == Booking.Display.CHECKED_IN && at != null
                && at.toLocalDate().equals(b.localDate());
        binding.checkedInRow.setVisibility(checkedIn ? View.VISIBLE : View.GONE);
        if (checkedIn) {
            binding.checkedInAt.setText(TimeUtils.formatMinute(at.getHour() * 60 + at.getMinute()));
        }

        // Mã check-in và hai nút chỉ có ý nghĩa khi lượt còn sắp tới (đã đặt, chưa hết giờ).
        boolean upcoming = display == Booking.Display.UPCOMING;
        binding.codeCard.setVisibility(upcoming ? View.VISIBLE : View.GONE);
        binding.actions.setVisibility(upcoming ? View.VISIBLE : View.GONE);
        if (upcoming) {
            binding.code.setText(CheckInCode.display(b.id));
            if (BookingRules.canCheckIn(b, now)) {
                binding.codeNote.setText(R.string.checkin_code_note_open);
            } else {
                LocalDateTime opens = BookingRules.checkInOpensAt(b);
                binding.codeNote.setText(getString(R.string.checkin_code_note,
                        CheckInText.opensAt(requireContext(), opens, today)));
            }
            boolean canCancel = BookingRules.canCancel(b, now);
            binding.cancelButton.setVisibility(canCancel ? View.VISIBLE : View.GONE);
            binding.cancelHint.setVisibility(canCancel ? View.GONE : View.VISIBLE);
        } else {
            binding.cancelHint.setVisibility(View.GONE);
        }
    }

    /** Bìa và địa chỉ lấy từ sân (đọc thêm một lần); sân đã bị xóa hẳn thì chỉ ẩn địa chỉ. */
    private void renderCourt(@Nullable Court c) {
        if (c == null) {
            return;
        }
        binding.cover.setSport(c.sportEnum());
        binding.cover.setImageUrl(c.imageUrl);
        binding.address.setText(c.address);
        binding.address.setVisibility(c.address == null || c.address.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void copyCode() {
        UiState<Booking> s = viewModel.booking().getValue();
        if (s == null || s.data == null) {
            return;
        }
        ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) {
            return;
        }
        cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.checkin_code_label),
                CheckInCode.display(s.data.id)));
        // Android 13+ tự hiện thông báo "đã sao chép" của hệ thống: không báo lặp lại.
        if (Build.VERSION.SDK_INT < 33) {
            Snackbar.make(binding.getRoot(), R.string.checkin_code_copied, Snackbar.LENGTH_SHORT)
                    .setAnchorView(binding.actions).show();
        }
    }

    private void confirmCancel() {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.booking_cancel_confirm)
                .setNegativeButton(R.string.action_keep, null)
                .setPositiveButton(R.string.booking_cancel, (d, w) -> viewModel.cancel())
                .show();
    }

    private void renderCancel(@Nullable UiState<Integer> state) {
        if (state == null || state.status == UiState.Status.LOADING) {
            binding.cancelButton.setEnabled(state == null);
            return;
        }
        binding.cancelButton.setEnabled(true);
        int message = state.status == UiState.Status.SUCCESS ? state.data : state.messageRes;
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
        viewModel.cancelShown();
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
