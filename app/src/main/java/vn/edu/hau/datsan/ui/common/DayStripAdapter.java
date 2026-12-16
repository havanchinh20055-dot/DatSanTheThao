package vn.edu.hau.datsan.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.util.DateText;

/** Dải ngày cuộn ngang (thứ + ngày), ngày đang chọn tô màu nhấn, hôm nay ghi "Hôm nay". */
public class DayStripAdapter extends RecyclerView.Adapter<DayStripAdapter.Holder> {
    public interface Listener {
        void onDaySelected(LocalDate d);
    }

    private final LocalDate first;
    private final int count;
    private final LocalDate today;
    private final Listener listener;
    private LocalDate selected;

    public DayStripAdapter(LocalDate first, int count, LocalDate today, LocalDate selected, Listener listener) {
        this.first = first;
        this.count = count;
        this.today = today;
        this.selected = selected;
        this.listener = listener;
    }

    public int positionOf(LocalDate d) {
        return (int) ChronoUnit.DAYS.between(first, d);
    }

    public void setSelected(LocalDate d) {
        int old = positionOf(selected);
        selected = d;
        notifyItemChanged(old);
        notifyItemChanged(positionOf(d));
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_day, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        LocalDate d = first.plusDays(position);
        boolean on = d.equals(selected);
        boolean past = d.isBefore(today);
        Context ctx = h.itemView.getContext();
        h.weekday.setText(d.equals(today) ? ctx.getString(R.string.day_today) : DateText.weekdayShort(d.getDayOfWeek()));
        h.number.setText(String.valueOf(d.getDayOfMonth()));
        h.itemView.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx,
                on ? R.color.ds_accent : R.color.ds_card)));
        h.weekday.setTextColor(ContextCompat.getColor(ctx, on ? R.color.ds_on_accent
                : past ? R.color.ds_text_tertiary : R.color.ds_text_secondary));
        h.number.setTextColor(ContextCompat.getColor(ctx, on ? R.color.ds_on_accent
                : past ? R.color.ds_text_tertiary : R.color.ds_text));
        h.itemView.setSelected(on);
        h.itemView.setContentDescription(DateText.full(d));
        h.itemView.setOnClickListener(v -> {
            if (!d.equals(selected)) listener.onDaySelected(d);
        });
    }

    @Override
    public int getItemCount() {
        return count;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView weekday;
        final TextView number;

        Holder(View v) {
            super(v);
            weekday = v.findViewById(R.id.weekday);
            number = v.findViewById(R.id.dayNumber);
        }
    }
}
