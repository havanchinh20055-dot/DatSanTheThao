package vn.edu.hau.sporthub.ui.player;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Consumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.databinding.ItemBookingBinding;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Thẻ lượt đặt trong "Lịch của tôi": sân, ngày giờ, tổng tiền, nhãn trạng thái, nút Hủy nếu còn hủy được. */
public class BookingAdapter extends ListAdapter<BookingAdapter.Row, BookingAdapter.Holder> {
    /** Một thẻ, đã tính sẵn theo giờ hiện tại (trạng thái hiển thị, còn hủy được không). */
    public static final class Row {
        public final Booking booking;
        public final Booking.Display display;
        public final boolean canCancel;
        final LocalDate today;

        public Row(Booking booking, Booking.Display display, boolean canCancel, LocalDate today) {
            this.booking = booking;
            this.display = display;
            this.canCancel = canCancel;
            this.today = today;
        }
    }

    private final Consumer<Booking> onCancel;

    public BookingAdapter(Consumer<Booking> onCancel) {
        super(DIFF);
        this.onCancel = onCancel;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemBookingBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Row r = getItem(position);
        Booking b = r.booking;
        Context ctx = h.b.getRoot().getContext();
        h.b.courtName.setText(b.courtName);
        String time = ctx.getString(R.string.court_hours_range,
                TimeUtils.formatMinute(b.startMinute), TimeUtils.formatMinute(b.endMinute));
        h.b.when.setText(ctx.getString(R.string.booking_when, dayLabel(ctx, b.localDate(), r.today), time));
        h.b.total.setText(MoneyFormat.full(b.totalPrice));
        bindStatus(h, r.display);
        boolean upcoming = r.display == Booking.Display.UPCOMING;
        h.b.cancelButton.setVisibility(upcoming && r.canCancel ? View.VISIBLE : View.GONE);
        h.b.cancelHint.setVisibility(upcoming && !r.canCancel ? View.VISIBLE : View.GONE);
        h.b.cancelButton.setOnClickListener(v -> onCancel.accept(b));
    }

    /** "Hôm nay", "Ngày mai", "Hôm qua" hoặc "T6, 18/12". */
    static String dayLabel(Context ctx, LocalDate d, LocalDate today) {
        switch (DateText.relative(d, today)) {
            case TODAY:
                return ctx.getString(R.string.day_today);
            case TOMORROW:
                return ctx.getString(R.string.day_tomorrow);
            case YESTERDAY:
                return ctx.getString(R.string.day_yesterday);
            default:
                String[] names = ctx.getResources().getStringArray(R.array.weekdays_short);
                return ctx.getString(R.string.date_full, names[d.getDayOfWeek().getValue() - 1], DateText.dayMonth(d));
        }
    }

    private static void bindStatus(Holder h, Booking.Display d) {
        @StringRes int label;
        @ColorRes int fg;
        @ColorRes int bg;
        switch (d) {
            case CHECKED_IN:
                label = R.string.status_checked_in;
                fg = R.color.sh_ok_fg;
                bg = R.color.sh_ok_bg;
                break;
            case CANCELLED:
                label = R.string.status_cancelled;
                fg = R.color.sh_bad_fg;
                bg = R.color.sh_bad_bg;
                break;
            case NO_SHOW:
                label = R.string.status_no_show;
                fg = R.color.sh_text_secondary;
                bg = R.color.sh_chip_bg;
                break;
            default:
                label = R.string.status_booked;
                fg = R.color.sh_wait_fg;
                bg = R.color.sh_wait_bg;
                break;
        }
        Context ctx = h.b.getRoot().getContext();
        h.b.status.setText(label);
        h.b.status.setTextColor(ContextCompat.getColor(ctx, fg));
        h.b.status.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bg)));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemBookingBinding b;

        Holder(ItemBookingBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    private static final DiffUtil.ItemCallback<Row> DIFF = new DiffUtil.ItemCallback<Row>() {
        @Override
        public boolean areItemsTheSame(@NonNull Row a, @NonNull Row b) {
            return Objects.equals(a.booking.id, b.booking.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Row a, @NonNull Row b) {
            Booking x = a.booking;
            Booking y = b.booking;
            return a.display.equals(b.display) && a.canCancel == b.canCancel && a.today.equals(b.today)
                    && Objects.equals(x.courtName, y.courtName) && Objects.equals(x.date, y.date)
                    && x.startMinute == y.startMinute && x.endMinute == y.endMinute && x.totalPrice == y.totalPrice;
        }
    };
}
