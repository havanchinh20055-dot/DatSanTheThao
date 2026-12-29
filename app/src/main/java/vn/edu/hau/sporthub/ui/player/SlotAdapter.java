package vn.edu.hau.sporthub.ui.player;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.function.IntConsumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.ItemSlotBinding;
import vn.edu.hau.sporthub.util.BookingRules;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Lưới khung giờ 1 tiếng của một ngày ("06:00 – 07:00"). Bấm khung nào thì báo phút bắt đầu của khung đó. */
public class SlotAdapter extends ListAdapter<SlotAdapter.Cell, SlotAdapter.Holder> {
    /** Một ô trên lưới: phút bắt đầu và trạng thái tô màu. */
    public static final class Cell {
        public final int minute;
        public final SlotPlanner.State state;

        public Cell(int minute, SlotPlanner.State state) {
            this.minute = minute;
            this.state = state;
        }
    }

    private final IntConsumer onClick;

    public SlotAdapter(IntConsumer onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemSlotBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Cell c = getItem(position);
        h.b.cell.setText(h.b.cell.getContext().getString(R.string.court_hours_range,
                TimeUtils.formatMinute(c.minute), TimeUtils.formatMinute(c.minute + BookingRules.SLOT_MINUTES)));
        h.b.cell.setBackgroundResource(background(c.state));
        h.b.cell.setTextColor(ContextCompat.getColor(h.b.cell.getContext(), textColor(c.state)));
        boolean clickable = c.state == SlotPlanner.State.FREE || c.state == SlotPlanner.State.SELECTED;
        h.b.cell.setEnabled(clickable);
        h.b.cell.setOnClickListener(clickable ? v -> onClick.accept(c.minute) : null);
    }

    @DrawableRes
    private static int background(SlotPlanner.State s) {
        switch (s) {
            case TAKEN:
                return R.drawable.bg_slot_taken;
            case PAST:
                return R.drawable.bg_slot_past;
            case SELECTED:
                return R.drawable.bg_slot_selected;
            default:
                return R.drawable.bg_slot_free;
        }
    }

    @ColorRes
    private static int textColor(SlotPlanner.State s) {
        switch (s) {
            case TAKEN:
                return R.color.sh_bad_fg;
            case PAST:
                return R.color.sh_slot_taken_text;
            case SELECTED:
                return R.color.sh_on_accent;
            default:
                return R.color.sh_ok_fg;
        }
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemSlotBinding b;

        Holder(ItemSlotBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    private static final DiffUtil.ItemCallback<Cell> DIFF = new DiffUtil.ItemCallback<Cell>() {
        @Override
        public boolean areItemsTheSame(@NonNull Cell a, @NonNull Cell b) {
            return a.minute == b.minute;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Cell a, @NonNull Cell b) {
            return a.state.equals(b.state);
        }
    };
}
