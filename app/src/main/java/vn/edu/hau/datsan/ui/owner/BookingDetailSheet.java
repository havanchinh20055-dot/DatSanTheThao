package vn.edu.hau.datsan.ui.owner;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.BookingStatus;
import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.ui.common.AccountFragment;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.MoneyFormat;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.TimeRules;

/**
 * Chi tiết một lượt đặt cho chủ sân: khách (bấm để gọi), giờ, tiền, trạng thái;
 * "Check-in hộ" khi đang trong giờ check-in, "Hủy lượt đặt" khi chưa tới giờ chơi.
 * Khi có thay đổi, gửi FragmentResult {@link #REQUEST} kèm thông báo để màn lịch tải lại.
 */
public class BookingDetailSheet extends BottomSheetDialogFragment {
    public static final String TAG = "booking_detail";
    public static final String REQUEST = "booking_changed";
    public static final String KEY_MESSAGE = "message";

    private static final String ARG_ID = "id";
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter HH_MM_DATE = DateTimeFormatter.ofPattern("HH:mm, dd/MM/yyyy");

    public static BookingDetailSheet newInstance(long bookingId) {
        Bundle b = new Bundle();
        b.putLong(ARG_ID, bookingId);
        BookingDetailSheet s = new BookingDetailSheet();
        s.setArguments(b);
        return s;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.sheet_booking_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        BookingDetails d = ServiceLocator.bookings().findDetails(requireArguments().getLong(ARG_ID));
        if (d == null) {
            dismissAllowingStateLoss();
            return;
        }
        Booking b = d.booking;
        LocalDateTime now = LocalDateTime.now();

        ((TextView) v.findViewById(R.id.court)).setText(d.court.name);
        ((TextView) v.findViewById(R.id.when)).setText(
                DateText.full(b.date) + " · " + DateText.hourRange(b.startHour, b.endHour));
        bindStatus(v.findViewById(R.id.status), b, now);
        bindCustomer(v, d.user);

        ((TextView) v.findViewById(R.id.money)).setText(
                getString(R.string.bd_money_value, MoneyFormat.full(b.totalPrice)));
        TextView bookedAt = v.findViewById(R.id.bookedAt);
        bookedAt.setText(b.createdAt == null ? "—" : time(b.createdAt).format(HH_MM_DATE));
        View checkedInRow = v.findViewById(R.id.checkedInRow);
        checkedInRow.setVisibility(b.checkedInAt == null ? View.GONE : View.VISIBLE);
        if (b.checkedInAt != null) {
            ((TextView) v.findViewById(R.id.checkedInAt)).setText(time(b.checkedInAt).format(HH_MM));
        }

        boolean booked = b.status == BookingStatus.BOOKED;
        TimeRules.CheckInState cis = TimeRules.checkInState(b.date, b.startHour, b.endHour, now);
        View checkIn = v.findViewById(R.id.checkIn);
        checkIn.setVisibility(booked && cis == TimeRules.CheckInState.OPEN ? View.VISIBLE : View.GONE);
        checkIn.setOnClickListener(x -> doCheckIn(d));

        View cancel = v.findViewById(R.id.cancel);
        cancel.setVisibility(booked && !TimeRules.isSlotPast(b.date, b.startHour, now) ? View.VISIBLE : View.GONE);
        cancel.setOnClickListener(x -> confirmCancel(d));

        TextView hint = v.findViewById(R.id.hint);
        if (booked && cis == TimeRules.CheckInState.TOO_EARLY) {
            hint.setText(getString(R.string.bd_hint_too_early,
                    TimeRules.checkInOpensAt(b.date, b.startHour).format(HH_MM)));
            hint.setVisibility(View.VISIBLE);
        } else {
            hint.setVisibility(View.GONE);
        }
    }

    private void bindStatus(TextView pill, Booking b, LocalDateTime now) {
        int text;
        @ColorRes int bg;
        @ColorRes int fg;
        if (b.status == BookingStatus.CANCELLED) {
            text = R.string.bd_status_cancelled;
            bg = R.color.ds_chip_bg;
            fg = R.color.ds_text_secondary;
        } else {
            switch (ScheduleGrid.status(b, now)) {
                case ARRIVED:
                    text = R.string.bd_status_arrived;
                    bg = R.color.ds_ok_bg;
                    fg = R.color.ds_ok_fg;
                    break;
                case ABSENT:
                    text = R.string.bd_status_absent;
                    bg = R.color.ds_bad_bg;
                    fg = R.color.ds_bad_fg;
                    break;
                default:
                    text = R.string.bd_status_waiting;
                    bg = R.color.ds_wait_bg;
                    fg = R.color.ds_wait_fg;
            }
        }
        pill.setText(text);
        pill.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), bg));
        pill.setTextColor(ContextCompat.getColor(requireContext(), fg));
    }

    private void bindCustomer(View v, User u) {
        ((TextView) v.findViewById(R.id.avatar)).setText(AccountFragment.initial(u));
        ((TextView) v.findViewById(R.id.name)).setText(u.fullName);
        ((TextView) v.findViewById(R.id.phone)).setText(groupPhone(u.phone));
        View call = v.findViewById(R.id.call);
        call.setContentDescription(getString(R.string.bd_call_desc, u.fullName));
        call.setOnClickListener(x -> {
            try {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + u.phone)));
            } catch (ActivityNotFoundException ignored) {
                // Máy không có ứng dụng gọi điện: số vẫn hiển thị để chủ sân tự gọi.
            }
        });
    }

    private void doCheckIn(BookingDetails d) {
        boolean ok = ServiceLocator.bookings().ownerCheckIn(d.booking.id, LocalDateTime.now());
        finish(ok ? getString(R.string.bd_checked_in_msg, d.user.fullName) : getString(R.string.bd_action_failed));
    }

    private void confirmCancel(BookingDetails d) {
        Booking b = d.booking;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.bd_cancel_title)
                .setMessage(getString(R.string.bd_cancel_msg, d.user.fullName,
                        DateText.hourRange(b.startHour, b.endHour), DateText.relative(b.date,
                                LocalDateTime.now().toLocalDate())))
                .setNegativeButton(R.string.keep, null)
                .setPositiveButton(R.string.bd_cancel_confirm, (dlg, w) -> {
                    boolean ok = ServiceLocator.bookings().cancel(b.id, Role.OWNER, LocalDateTime.now());
                    finish(ok ? getString(R.string.bd_cancelled_msg, d.user.fullName)
                            : getString(R.string.bd_action_failed));
                })
                .show();
    }

    private void finish(String message) {
        Bundle r = new Bundle();
        r.putString(KEY_MESSAGE, message);
        getParentFragmentManager().setFragmentResult(REQUEST, r);
        dismiss();
    }

    private static LocalDateTime time(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
    }

    /** "0911111111" → "0911 111 111" cho dễ đọc. */
    static String groupPhone(String p) {
        if (p == null || p.length() != 10) return p;
        return p.substring(0, 4) + " " + p.substring(4, 7) + " " + p.substring(7);
    }
}
