package vn.edu.hau.sporthub.ui.player;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Consumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.databinding.ItemBookingBinding;
import vn.edu.hau.sporthub.ui.common.StatusPill;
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
        /** Lượt hôm nay, chưa kết thúc: hiện nút Check-in. */
        public final boolean checkInToday;
        final LocalDate today;

        public Row(Booking booking, Booking.Display display, boolean canCancel, boolean checkInToday,
                   LocalDate today) {
            this.booking = booking;
            this.display = display;
            this.canCancel = canCancel;
            this.checkInToday = checkInToday;
            this.today = today;
        }
    }

    private final Consumer<Booking> onCancel;
    private final Runnable onCheckIn;

    public BookingAdapter(Consumer<Booking> onCancel, Runnable onCheckIn) {
        super(DIFF);
        this.onCancel = onCancel;
        this.onCheckIn = onCheckIn;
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
        StatusPill.bind(h.b.status, r.display);
        boolean upcoming = r.display == Booking.Display.UPCOMING;
        h.b.cancelButton.setVisibility(upcoming && r.canCancel ? View.VISIBLE : View.GONE);
        h.b.cancelHint.setVisibility(upcoming && !r.canCancel ? View.VISIBLE : View.GONE);
        h.b.cancelButton.setOnClickListener(v -> onCancel.accept(b));
        h.b.checkInButton.setVisibility(upcoming && r.checkInToday ? View.VISIBLE : View.GONE);
        h.b.checkInButton.setOnClickListener(v -> onCheckIn.run());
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
            return a.display.equals(b.display) && a.canCancel == b.canCancel && a.checkInToday == b.checkInToday && a.today.equals(b.today)
                    && Objects.equals(x.courtName, y.courtName) && Objects.equals(x.date, y.date)
                    && x.startMinute == y.startMinute && x.endMinute == y.endMinute && x.totalPrice == y.totalPrice;
        }
    };
}
