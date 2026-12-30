package vn.edu.hau.sporthub.ui.owner;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;
import java.util.function.Consumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.ItemOwnerCourtBinding;
import vn.edu.hau.sporthub.ui.common.Pill;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Danh sách sân của chủ sân. ListAdapter + DiffUtil chỉ vẽ lại thẻ nào thật sự đổi. */
public class OwnerCourtAdapter extends ListAdapter<Court, OwnerCourtAdapter.Holder> {
    private final Consumer<Court> onClick;
    private final Consumer<Court> onQr;

    public OwnerCourtAdapter(Consumer<Court> onClick, Consumer<Court> onQr) {
        super(DIFF);
        this.onClick = onClick;
        this.onQr = onQr;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemOwnerCourtBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Court c = getItem(position);
        Context ctx = h.b.getRoot().getContext();
        Sport sport = c.sportEnum();
        h.b.cover.setSport(sport);
        h.b.cover.setImageUrl(c.imageUrl);
        h.b.name.setText(c.name);
        Pill.court(h.b.status, c);
        String sportLabel = sport == null ? "" : ctx.getString(sport.labelRes);
        h.b.meta.setText(ctx.getString(R.string.court_meta, sportLabel, c.address));
        h.b.price.setText(ctx.getString(R.string.court_price_per_hour, MoneyFormat.full(c.pricePerHour)));
        h.b.hours.setText(ctx.getString(R.string.court_hours_range,
                TimeUtils.formatMinute(c.openMinute), TimeUtils.formatMinute(c.closeMinute)));
        h.b.card.setOnClickListener(v -> onClick.accept(c));
        h.b.qrButton.setOnClickListener(v -> onQr.accept(c));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemOwnerCourtBinding b;

        Holder(ItemOwnerCourtBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    public static final DiffUtil.ItemCallback<Court> DIFF = new DiffUtil.ItemCallback<Court>() {
        @Override
        public boolean areItemsTheSame(@NonNull Court a, @NonNull Court b) {
            return Objects.equals(a.id, b.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Court a, @NonNull Court b) {
            return Objects.equals(a.name, b.name) && Objects.equals(a.sport, b.sport)
                    && Objects.equals(a.address, b.address) && a.pricePerHour == b.pricePerHour
                    && a.openMinute == b.openMinute && a.closeMinute == b.closeMinute
                    && Objects.equals(a.imageUrl, b.imageUrl)
                    && a.active == b.active && Objects.equals(a.hiddenBy, b.hiddenBy);
        }
    };
}
