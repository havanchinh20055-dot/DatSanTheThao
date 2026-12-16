package vn.edu.hau.datsan.ui.player;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.time.LocalDate;
import java.time.LocalDateTime;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.repo.BookingRepository;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.MoneyFormat;
import vn.edu.hau.datsan.util.PriceCalculator;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Bảng xác nhận: sân, ngày, giờ, tiền từng khung (đánh dấu giờ vàng), tổng, "Thanh toán tại sân". */
public class BookingConfirmSheet extends BottomSheetDialogFragment {
    public static final String REQUEST = "book_result";
    public static final String KEY_STATUS = "status";
    private static final String ARG_COURT = "court";
    private static final String ARG_DATE = "date";
    private static final String ARG_START = "start";
    private static final String ARG_END = "end";

    public static BookingConfirmSheet newInstance(long courtId, LocalDate date, int start, int end) {
        Bundle b = new Bundle();
        b.putLong(ARG_COURT, courtId);
        b.putString(ARG_DATE, date.toString());
        b.putInt(ARG_START, start);
        b.putInt(ARG_END, end);
        BookingConfirmSheet s = new BookingConfirmSheet();
        s.setArguments(b);
        return s;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.sheet_booking_confirm, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        Bundle a = requireArguments();
        long courtId = a.getLong(ARG_COURT);
        LocalDate date = LocalDate.parse(a.getString(ARG_DATE));
        int start = a.getInt(ARG_START);
        int end = a.getInt(ARG_END);
        Court court = ServiceLocator.courts().findById(courtId);
        if (court == null) {
            dismiss();
            return;
        }
        ((TextView) v.findViewById(R.id.courtName)).setText(court.name);
        ((TextView) v.findViewById(R.id.dateText)).setText(DateText.full(date));
        ((TextView) v.findViewById(R.id.timeText)).setText(getString(R.string.booking_summary,
                end - start, DateText.hourRange(start, end)));

        LinearLayout rows = v.findViewById(R.id.rows);
        for (int h = start; h < end; h++) rows.addView(row(h, court));
        ((TextView) v.findViewById(R.id.total)).setText(MoneyFormat.full(
                PriceCalculator.totalPrice(start, end, court.priceNormal, court.pricePeak)));

        v.findViewById(R.id.confirmButton).setOnClickListener(x -> {
            x.setEnabled(false);
            long userId = new SessionManager(requireContext()).userId();
            Court fresh = ServiceLocator.courts().findById(courtId);
            BookingRepository.BookStatus st = fresh == null || !fresh.open
                    ? BookingRepository.BookStatus.COURT_CLOSED
                    : ServiceLocator.bookings().book(userId, fresh, date, start, end,
                            LocalDateTime.now());
            Bundle result = new Bundle();
            result.putString(KEY_STATUS, st.name());
            getParentFragmentManager().setFragmentResult(REQUEST, result);
            dismiss();
        });
    }

    /** Một dòng "17:00–18:00  [Giờ vàng]  130.000đ". */
    private View row(int h, Court c) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Math.round(getResources().getDisplayMetrics().density * 4);
        row.setPadding(0, pad, 0, pad);

        TextView time = text(DateText.hourRange(h, h + 1), R.style.TextAppearance_DatSan_BodyMedium, R.color.ds_text);
        row.addView(time, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (PriceCalculator.isPeakHour(h)) {
            TextView peak = text(getString(R.string.confirm_peak), R.style.TextAppearance_DatSan_LabelSmall,
                    R.color.ds_wait_fg);
            peak.setBackgroundResource(R.drawable.bg_pill);
            peak.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.ds_wait_bg));
            peak.setPadding(pad * 2, pad / 2, pad * 2, pad / 2);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(pad * 3);
            row.addView(peak, lp);
        }
        row.addView(text(MoneyFormat.full(PriceCalculator.priceForHour(h, c.priceNormal, c.pricePeak)),
                R.style.TextAppearance_DatSan_TitleSmall, R.color.ds_text));
        return row;
    }

    private TextView text(String s, int appearance, int color) {
        TextView t = new TextView(requireContext());
        t.setText(s);
        t.setTextAppearance(appearance);
        t.setTextColor(ContextCompat.getColor(requireContext(), color));
        return t;
    }
}
