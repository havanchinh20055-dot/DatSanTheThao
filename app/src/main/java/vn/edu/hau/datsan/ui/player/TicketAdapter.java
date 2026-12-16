package vn.edu.hau.datsan.ui.player;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Booking;
import vn.edu.hau.datsan.data.model.BookingDetails;
import vn.edu.hau.datsan.data.model.BookingStatus;
import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.ui.common.CourtCover;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.MoneyFormat;
import vn.edu.hau.datsan.util.TimeRules;

/** Vé lượt đặt ở "Lịch đặt của tôi". */
public class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.Holder> {
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    public interface Listener {
        void onOpenCourt(BookingDetails d);

        void onCancel(BookingDetails d);

        void onScan(BookingDetails d);
    }

    private final Listener listener;
    private final List<BookingDetails> items = new ArrayList<>();
    private LocalDateTime now = LocalDateTime.now();

    public TicketAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<BookingDetails> list, LocalDateTime now) {
        this.now = now;
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ticket, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class Holder extends RecyclerView.ViewHolder {
        final CourtCover cover;
        final TextView name;
        final TextView when;
        final TextView price;
        final TextView status;
        final MaterialButton cancel;
        final MaterialButton scan;
        BookingDetails item;

        Holder(View v) {
            super(v);
            cover = v.findViewById(R.id.cover);
            name = v.findViewById(R.id.name);
            when = v.findViewById(R.id.when);
            price = v.findViewById(R.id.price);
            status = v.findViewById(R.id.status);
            cancel = v.findViewById(R.id.cancelButton);
            scan = v.findViewById(R.id.scanButton);
            v.setOnClickListener(x -> listener.onOpenCourt(item));
            cancel.setOnClickListener(x -> listener.onCancel(item));
            scan.setOnClickListener(x -> listener.onScan(item));
        }

        void bind(BookingDetails d) {
            item = d;
            Booking b = d.booking;
            Context ctx = itemView.getContext();
            if (d.court != null) {
                cover.setCourt(d.court);
                name.setText(d.court.name);
            }
            when.setText(DateText.relative(b.date, now.toLocalDate()) + " · "
                    + DateText.hourRange(b.startHour, b.endHour));
            price.setText(MoneyFormat.full(b.totalPrice));

            cancel.setVisibility(View.GONE);
            scan.setVisibility(View.GONE);
            if (b.status == BookingStatus.CANCELLED) {
                pill(b.cancelledBy == Role.OWNER ? ctx.getString(R.string.ticket_cancelled_owner)
                        : ctx.getString(R.string.ticket_cancelled), R.color.ds_bad_bg, R.color.ds_bad_fg);
            } else if (b.status == BookingStatus.CHECKED_IN) {
                pill(ctx.getString(R.string.ticket_checked_in), R.color.ds_ok_bg, R.color.ds_ok_fg);
            } else if (b.isAbsent(now)) {
                pill(ctx.getString(R.string.ticket_absent), R.color.ds_bad_bg, R.color.ds_bad_fg);
            } else {
                bindUpcoming(ctx, b);
            }
            boolean faded = b.status == BookingStatus.CANCELLED;
            itemView.setAlpha(faded ? 0.75f : 1f);
            itemView.setContentDescription(name.getText() + ", " + when.getText() + ", " + status.getText());
        }

        private void bindUpcoming(Context ctx, Booking b) {
            TimeRules.CheckInState st = TimeRules.checkInState(b.date, b.startHour, b.endHour, now);
            boolean canCancel = TimeRules.canCancel(b.date, b.startHour, now);
            if (st == TimeRules.CheckInState.OPEN) {
                pill(ctx.getString(R.string.ticket_not_checked_in), R.color.ds_wait_bg, R.color.ds_wait_fg);
            } else if (canCancel) {
                pill(ctx.getString(R.string.ticket_free_cancel), R.color.ds_ok_bg, R.color.ds_ok_fg);
            } else {
                pill(ctx.getString(R.string.ticket_checkin_from,
                        TimeRules.checkInOpensAt(b.date, b.startHour).format(HM)), R.color.ds_wait_bg, R.color.ds_wait_fg);
            }
            cancel.setVisibility(canCancel ? View.VISIBLE : View.GONE);
            scan.setVisibility(View.VISIBLE);
            scan.setEnabled(st == TimeRules.CheckInState.OPEN);
        }

        private void pill(String text, int bg, int fg) {
            Context ctx = status.getContext();
            status.setText(text);
            status.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bg)));
            status.setTextColor(ContextCompat.getColor(ctx, fg));
        }
    }
}
