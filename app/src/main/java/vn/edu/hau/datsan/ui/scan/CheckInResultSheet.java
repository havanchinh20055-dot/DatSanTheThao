package vn.edu.hau.datsan.ui.scan;

import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.ui.common.CourtCover;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.ServiceLocator;

/** Thẻ kết quả sau khi quét: thành công / đã check-in / còn sớm / không có lượt / mã sai. */
public class CheckInResultSheet extends BottomSheetDialogFragment {
    public static final String TAG = "checkin_result";
    public static final String REQUEST = "checkin_result_action";
    public static final String KEY_ACTION = "action";
    public static final String KEY_COURT = "court";

    /** Người dùng chọn gì khi đóng thẻ. */
    public enum Action { DONE, RESCAN, BOOK, DISMISSED }

    private static final String ARG_KIND = "kind";
    private static final String ARG_COURT = "court";
    private static final String ARG_BOOKING = "booking";
    private static final String ARG_OPENS = "opens";
    private static final String ARG_CAN_BOOK = "canBook";
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private Action chosen = Action.DISMISSED;

    public static CheckInResultSheet newInstance(ScanResolver.Outcome o) {
        Bundle b = new Bundle();
        b.putString(ARG_KIND, o.kind.name());
        b.putLong(ARG_COURT, o.court == null ? -1 : o.court.id);
        b.putLong(ARG_BOOKING, o.details == null ? -1 : o.details.booking.id);
        if (o.opensAt != null) b.putString(ARG_OPENS, o.opensAt.format(HH_MM));
        b.putBoolean(ARG_CAN_BOOK, o.canBook());
        CheckInResultSheet s = new CheckInResultSheet();
        s.setArguments(b);
        return s;
    }

    /** Loại kết quả đang hiển thị. */
    public ScanResolver.Kind kind() {
        return ScanResolver.Kind.valueOf(requireArguments().getString(ARG_KIND));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.sheet_checkin_result, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        Bundle a = requireArguments();
        ScanResolver.Kind kind = kind();
        long courtId = a.getLong(ARG_COURT);
        long bookingId = a.getLong(ARG_BOOKING);
        Court court = courtId > 0 ? ServiceLocator.courts().findById(courtId) : null;
        BookingDetails details = bookingId > 0 ? ServiceLocator.bookings().findDetails(bookingId) : null;

        TextView title = v.findViewById(R.id.title);
        TextView message = v.findViewById(R.id.message);
        MaterialButton primary = v.findViewById(R.id.primaryButton);
        MaterialButton secondary = v.findViewById(R.id.secondaryButton);

        switch (kind) {
            case SUCCESS:
                icon(v, R.drawable.ic_check, R.color.ds_ok_bg, R.color.ds_ok_fg);
                title.setText(R.string.scan_ok_title);
                message.setText(R.string.scan_ok_msg);
                button(primary, R.string.scan_done, Action.DONE);
                break;
            case ALREADY:
                icon(v, R.drawable.ic_done_all, R.color.ds_ok_bg, R.color.ds_ok_fg);
                title.setText(R.string.scan_already_title);
                message.setText(getString(R.string.scan_already_msg, checkedInTime(details)));
                button(primary, R.string.scan_done, Action.DONE);
                break;
            case TOO_EARLY:
                icon(v, R.drawable.ic_schedule, R.color.ds_wait_bg, R.color.ds_wait_fg);
                title.setText(R.string.scan_early_title);
                message.setText(getString(R.string.scan_early_msg, a.getString(ARG_OPENS, "")));
                button(primary, R.string.ok, Action.DONE);
                break;
            case NONE:
                icon(v, R.drawable.ic_event_busy, R.color.ds_wait_bg, R.color.ds_wait_fg);
                title.setText(R.string.scan_none_title);
                boolean canBook = a.getBoolean(ARG_CAN_BOOK);
                message.setText(canBook ? R.string.scan_none_msg : R.string.scan_none_closed_msg);
                if (canBook) {
                    button(primary, R.string.scan_book_court, Action.BOOK);
                    button(secondary, R.string.scan_again, Action.RESCAN);
                } else {
                    button(primary, R.string.scan_again, Action.RESCAN);
                }
                break;
            default:
                icon(v, R.drawable.ic_error_outline, R.color.ds_bad_bg, R.color.ds_bad_fg);
                title.setText(R.string.scan_invalid_title);
                message.setText(R.string.scan_invalid_msg);
                button(primary, R.string.scan_again, Action.RESCAN);
                break;
        }
        bindCard(v, kind, court, details);
    }

    private void bindCard(View v, ScanResolver.Kind kind, Court court, BookingDetails details) {
        View card = v.findViewById(R.id.detailCard);
        if (court == null) {
            card.setVisibility(View.GONE);
            return;
        }
        ((CourtCover) v.findViewById(R.id.cover)).setCourt(court);
        ((TextView) v.findViewById(R.id.courtName)).setText(court.name);
        TextView time = v.findViewById(R.id.timeText);
        if (kind != ScanResolver.Kind.NONE && details != null) {
            Booking b = details.booking;
            time.setText(getString(R.string.scan_time_line,
                    DateText.relative(b.date, LocalDate.now()), DateText.hourRange(b.startHour, b.endHour)));
        } else {
            time.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_place_small, 0, 0, 0);
            time.setText(court.fullAddress());
        }
    }

    private void icon(View v, @DrawableRes int icon, @ColorRes int bg, @ColorRes int fg) {
        v.findViewById(R.id.iconCircle).setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), bg)));
        ImageView iv = v.findViewById(R.id.icon);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), fg)));
    }

    private void button(MaterialButton b, int label, Action action) {
        b.setVisibility(View.VISIBLE);
        b.setText(label);
        b.setOnClickListener(x -> {
            chosen = action;
            dismiss();
        });
    }

    private static String checkedInTime(BookingDetails d) {
        if (d == null || d.booking.checkedInAt == null) return "";
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(d.booking.checkedInAt), ZoneId.systemDefault())
                .format(HH_MM);
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        if (getActivity() == null || getActivity().isChangingConfigurations()) return;
        Bundle r = new Bundle();
        r.putString(KEY_ACTION, chosen.name());
        r.putLong(KEY_COURT, requireArguments().getLong(ARG_COURT));
        getParentFragmentManager().setFragmentResult(REQUEST, r);
    }
}
