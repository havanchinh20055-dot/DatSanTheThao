package vn.edu.hau.sporthub.ui.player;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.ItemDayBinding;
import vn.edu.hau.sporthub.util.DateText;

/** Thanh 7 ngày đặt được ở chi tiết sân: "Hôm nay" hoặc thứ viết tắt, kèm ngày "18/12". */
public class DayStripAdapter extends RecyclerView.Adapter<DayStripAdapter.Holder> {
    private final IntConsumer onClick;
    private final List<LocalDate> days = new ArrayList<>();
    private LocalDate today;
    private int selected = -1;

    public DayStripAdapter(IntConsumer onClick) {
        this.onClick = onClick;
    }

    public void submit(List<LocalDate> list, LocalDate today, int selectedIndex) {
        days.clear();
        days.addAll(list);
        this.today = today;
        this.selected = selectedIndex;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemDayBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        LocalDate d = days.get(position);
        Context ctx = h.b.getRoot().getContext();
        boolean isSelected = position == selected;
        if (DateText.relative(d, today) == DateText.Relative.TODAY) {
            h.b.weekday.setText(R.string.day_today);
        } else {
            String[] names = ctx.getResources().getStringArray(R.array.weekdays_short);
            h.b.weekday.setText(names[d.getDayOfWeek().getValue() - 1]);
        }
        h.b.date.setText(DateText.dayMonth(d));
        h.b.day.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(ctx, isSelected ? R.color.sh_accent : R.color.sh_card)));
        h.b.weekday.setTextColor(ContextCompat.getColor(ctx,
                isSelected ? R.color.sh_on_accent : R.color.sh_text_secondary));
        h.b.date.setTextColor(ContextCompat.getColor(ctx, isSelected ? R.color.sh_on_accent : R.color.sh_text));
        h.b.day.setSelected(isSelected);
        h.b.day.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                onClick.accept(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemDayBinding b;

        Holder(ItemDayBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
