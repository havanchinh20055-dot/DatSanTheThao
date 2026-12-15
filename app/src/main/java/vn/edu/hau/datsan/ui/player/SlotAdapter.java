package vn.edu.hau.datsan.ui.player;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.util.DateText;
import vn.edu.hau.datsan.util.MoneyFormat;
import vn.edu.hau.datsan.util.PriceCalculator;

/** Lưới khung 1 giờ (06:00–22:00) của màn Đặt sân. */
public class SlotAdapter extends RecyclerView.Adapter<SlotAdapter.Holder> {
    static final String PAYLOAD_STATE = "state";

    public interface Listener {
        void onSlotTap(int hour);
    }

    private final List<Integer> hours = SlotPlanner.hours();
    private final SlotPlanner planner;
    private final Listener listener;
    private int priceNormal;
    private int pricePeak;

    public SlotAdapter(SlotPlanner planner, Listener listener) {
        this.planner = planner;
        this.listener = listener;
    }

    public void setPrices(int normal, int peak) {
        priceNormal = normal;
        pricePeak = peak;
        notifyItemRangeChanged(0, hours.size(), PAYLOAD_STATE);
    }

    /** Vẽ lại trạng thái mọi ô (không hiệu ứng nhấp nháy). */
    public void refreshStates() {
        notifyItemRangeChanged(0, hours.size(), PAYLOAD_STATE);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_slot, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(hours.get(position));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position, @NonNull List<Object> payloads) {
        h.bind(hours.get(position));
    }

    @Override
    public int getItemCount() {
        return hours.size();
    }

    class Holder extends RecyclerView.ViewHolder {
        final View cell;
        final TextView hour;
        final TextView sub;
        int boundHour;

        Holder(View v) {
            super(v);
            cell = v.findViewById(R.id.cell);
            hour = v.findViewById(R.id.hour);
            sub = v.findViewById(R.id.sub);
            cell.setOnClickListener(x -> {
                x.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                listener.onSlotTap(boundHour);
            });
        }

        void bind(int h) {
            boundHour = h;
            Context ctx = itemView.getContext();
            SlotPlanner.State s = planner.state(h);
            boolean peak = PriceCalculator.isPeakHour(h);
            int price = PriceCalculator.priceForHour(h, priceNormal, pricePeak);
            hour.setText(DateText.hour(h));

            int bg;
            int stroke = 0;
            int hourColor;
            int subColor;
            String subText;
            String desc;
            switch (s) {
                case TAKEN:
                    bg = R.color.ds_slot_taken;
                    hourColor = subColor = R.color.ds_slot_taken_text;
                    subText = ctx.getString(R.string.slot_taken);
                    desc = subText;
                    break;
                case MINE:
                    bg = R.color.ds_accent_soft;
                    stroke = R.color.ds_accent;
                    hourColor = subColor = R.color.ds_accent_strong;
                    subText = ctx.getString(R.string.slot_mine);
                    desc = subText;
                    break;
                case SELECTED:
                    bg = R.color.ds_accent;
                    hourColor = subColor = R.color.ds_on_accent;
                    subText = MoneyFormat.compact(price);
                    desc = ctx.getString(R.string.slot_selected_desc);
                    break;
                case PAST:
                    bg = R.color.ds_card;
                    stroke = R.color.ds_slot_border;
                    hourColor = subColor = R.color.ds_text_tertiary;
                    subText = MoneyFormat.compact(price);
                    desc = ctx.getString(R.string.slot_past_desc);
                    break;
                default:
                    bg = R.color.ds_card;
                    stroke = R.color.ds_slot_border;
                    hourColor = R.color.ds_text;
                    subColor = peak ? R.color.ds_wait_fg : R.color.ds_text_secondary;
                    subText = MoneyFormat.compact(price);
                    desc = ctx.getString(R.string.slot_free_desc, MoneyFormat.full(price));
            }
            GradientDrawable d = new GradientDrawable();
            d.setCornerRadius(ctx.getResources().getDisplayMetrics().density * 12);
            d.setColor(ContextCompat.getColor(ctx, bg));
            if (stroke != 0) {
                d.setStroke(Math.round(ctx.getResources().getDisplayMetrics().density * 1.5f),
                        ContextCompat.getColor(ctx, stroke));
            }
            cell.setBackground(d);
            hour.setTextColor(ContextCompat.getColor(ctx, hourColor));
            sub.setTextColor(ContextCompat.getColor(ctx, subColor));
            sub.setText(subText);
            boolean past = s == SlotPlanner.State.PAST;
            hour.setPaintFlags(past ? hour.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                    : hour.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            cell.setAlpha(past ? 0.45f : 1f);
            cell.setEnabled(s == SlotPlanner.State.FREE || s == SlotPlanner.State.SELECTED);
            cell.setContentDescription(ctx.getString(R.string.slot_desc, DateText.hour(h), desc));
        }
    }
}
