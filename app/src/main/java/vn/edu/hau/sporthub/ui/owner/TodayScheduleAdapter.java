package vn.edu.hau.sporthub.ui.owner;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.databinding.ItemScheduleBookingBinding;
import vn.edu.hau.sporthub.databinding.ItemScheduleHeaderBinding;
import vn.edu.hau.sporthub.ui.common.StatusPill;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Lịch hôm nay: dòng tiêu đề là tên sân, dưới đó là các lượt của sân (giờ, người đặt, SĐT, tiền, trạng thái). */
public class TodayScheduleAdapter extends ListAdapter<TodayScheduleAdapter.Row, RecyclerView.ViewHolder> {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_BOOKING = 1;

    /** Một dòng: tiêu đề sân (booking null) hoặc một lượt. */
    public static final class Row {
        final String courtName;
        final Booking booking;
        final Booking.Display display;
        /** null khi chưa đọc được số điện thoại. */
        final String phone;

        static Row header(String courtName) {
            return new Row(courtName, null, null, null);
        }

        static Row booking(Booking b, Booking.Display display, String phone) {
            return new Row(b.courtName, b, display, phone);
        }

        private Row(String courtName, Booking booking, Booking.Display display, String phone) {
            this.courtName = courtName;
            this.booking = booking;
            this.display = display;
            this.phone = phone;
        }
    }

    public TodayScheduleAdapter() {
        super(DIFF);
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).booking == null ? TYPE_HEADER : TYPE_BOOKING;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderHolder(ItemScheduleHeaderBinding.inflate(inf, parent, false));
        }
        return new BookingHolder(ItemScheduleBookingBinding.inflate(inf, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row r = getItem(position);
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).b.courtName.setText(r.courtName);
            return;
        }
        ItemScheduleBookingBinding b = ((BookingHolder) holder).b;
        Context ctx = b.getRoot().getContext();
        Booking k = r.booking;
        b.time.setText(ctx.getString(R.string.court_hours_range,
                TimeUtils.formatMinute(k.startMinute), TimeUtils.formatMinute(k.endMinute)));
        b.userName.setText(k.userName);
        b.phone.setText(r.phone);
        b.phone.setVisibility(r.phone == null || r.phone.isEmpty() ? View.GONE : View.VISIBLE);
        b.total.setText(MoneyFormat.full(k.totalPrice));
        StatusPill.bind(b.status, r.display);
    }

    static class HeaderHolder extends RecyclerView.ViewHolder {
        final ItemScheduleHeaderBinding b;

        HeaderHolder(ItemScheduleHeaderBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    static class BookingHolder extends RecyclerView.ViewHolder {
        final ItemScheduleBookingBinding b;

        BookingHolder(ItemScheduleBookingBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    private static final DiffUtil.ItemCallback<Row> DIFF = new DiffUtil.ItemCallback<Row>() {
        @Override
        public boolean areItemsTheSame(@NonNull Row a, @NonNull Row b) {
            if (a.booking == null || b.booking == null) {
                return a.booking == null && b.booking == null && Objects.equals(a.courtName, b.courtName);
            }
            return Objects.equals(a.booking.id, b.booking.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Row a, @NonNull Row b) {
            if (a.booking == null || b.booking == null) {
                return Objects.equals(a.courtName, b.courtName);
            }
            Booking x = a.booking;
            Booking y = b.booking;
            return Objects.equals(a.display, b.display) && Objects.equals(a.phone, b.phone)
                    && Objects.equals(x.userName, y.userName) && x.startMinute == y.startMinute
                    && x.endMinute == y.endMinute && x.totalPrice == y.totalPrice;
        }
    };
}
