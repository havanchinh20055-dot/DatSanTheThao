package vn.edu.hau.sporthub.ui.player;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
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
import vn.edu.hau.sporthub.ui.common.StatusPill;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/**
 * Thẻ lượt đặt trong "Lịch của tôi": khối ngày, sân, giờ, tổng tiền, nhãn trạng thái; lượt sắp tới có nút
 * Check-in (và Hủy nếu còn hủy được). Bấm vào thẻ để xem chi tiết và mã check-in.
 */
public class BookingAdapter extends ListAdapter<BookingAdapter.Row, BookingAdapter.Holder> {
    /** Một thẻ, đã tính sẵn theo giờ hiện tại (trạng thái hiển thị, còn hủy được không). */
    public static final class Row {
        public final Booking booking;
        public final Booking.Display display;
        public final boolean canCancel;
        /** Lượt sắp tới (đã đặt, chưa hết giờ): hiện nút Check-in. Chưa tới giờ thì màn check-in tự báo giờ mở. */
        public final boolean showCheckIn;
        final LocalDate today;

        public Row(Booking booking, Booking.Display display, boolean canCancel, boolean showCheckIn,
                   LocalDate today) {
            this.booking = booking;
            this.display = display;
            this.canCancel = canCancel;
            this.showCheckIn = showCheckIn;
            this.today = today;
        }
    }

    private final Consumer<Booking> onOpen;
    private final Consumer<Booking> onCancel;
    private final Runnable onCheckIn;

    public BookingAdapter(Consumer<Booking> onOpen, Consumer<Booking> onCancel, Runnable onCheckIn) {
        super(DIFF);
        this.onOpen = onOpen;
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
        LocalDate day = b.localDate();
        String[] weekdays = ctx.getResources().getStringArray(R.array.weekdays_short);
        h.b.weekday.setText(weekdays[day.getDayOfWeek().getValue() - 1]);
        h.b.dayMonth.setText(DateText.dayMonth(day));
        // Lượt hôm nay còn sắp tới: khối ngày tô màu nhấn để nổi bật giữa danh sách.
        boolean todayUpcoming = day.equals(r.today) && r.display == Booking.Display.UPCOMING;
        h.b.dateBlock.setBackgroundTintList(todayUpcoming
                ? ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.sh_accent)) : null);
        h.b.weekday.setTextColor(ContextCompat.getColor(ctx,
                todayUpcoming ? R.color.sh_on_accent : R.color.sh_accent_strong));
        h.b.dayMonth.setTextColor(ContextCompat.getColor(ctx,
                todayUpcoming ? R.color.sh_on_accent : R.color.sh_text));
        String time = ctx.getString(R.string.court_hours_range,
                TimeUtils.formatMinute(b.startMinute), TimeUtils.formatMinute(b.endMinute));
        // Khối ngày đã ghi thứ và ngày: dòng giờ chỉ thêm "Hôm nay / Ngày mai / Hôm qua" khi có.
        h.b.when.setText(DateText.relative(day, r.today) == DateText.Relative.OTHER ? time
                : ctx.getString(R.string.booking_when, dayLabel(ctx, day, r.today), time));
        h.b.total.setText(MoneyFormat.full(b.totalPrice));
        StatusPill.bind(h.b.status, r.display);
        boolean upcoming = r.display == Booking.Display.UPCOMING;
        h.b.cancelButton.setVisibility(upcoming && r.canCancel ? View.VISIBLE : View.GONE);
        h.b.cancelHint.setVisibility(upcoming && !r.canCancel ? View.VISIBLE : View.GONE);
        h.b.cancelButton.setOnClickListener(v -> onCancel.accept(b));
        h.b.checkInButton.setVisibility(upcoming && r.showCheckIn ? View.VISIBLE : View.GONE);
        h.b.checkInButton.setOnClickListener(v -> onCheckIn.run());
        h.b.card.setOnClickListener(v -> onOpen.accept(b));
    }

    /** "Hôm nay", "Ngày mai", "Hôm qua" hoặc "T6, 18/12". */
    public static String dayLabel(Context ctx, LocalDate d, LocalDate today) {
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
            return a.display.equals(b.display) && a.canCancel == b.canCancel && a.showCheckIn == b.showCheckIn && a.today.equals(b.today)
                    && Objects.equals(x.courtName, y.courtName) && Objects.equals(x.date, y.date)
                    && x.startMinute == y.startMinute && x.endMinute == y.endMinute && x.totalPrice == y.totalPrice;
        }
    };
}
