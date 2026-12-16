package vn.edu.hau.datsan.ui.owner;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.Objects;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.ui.common.CourtCover;
import vn.edu.hau.datsan.util.MoneyFormat;

/** Thẻ sân của chủ: ảnh, tên, công tắc nhận đặt, loại sân, giá, nút Mã QR và Sửa. */
public class OwnerCourtAdapter extends ListAdapter<Court, OwnerCourtAdapter.Holder> {
    public interface Listener {
        void onToggleOpen(Court c, boolean open);

        void onQr(Court c);

        void onEdit(Court c);
    }

    private static final DiffUtil.ItemCallback<Court> DIFF = new DiffUtil.ItemCallback<Court>() {
        @Override
        public boolean areItemsTheSame(@NonNull Court a, @NonNull Court b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Court a, @NonNull Court b) {
            return a.open == b.open && a.sport == b.sport && a.priceNormal == b.priceNormal
                    && a.pricePeak == b.pricePeak && Objects.equals(a.name, b.name)
                    && Objects.equals(a.courtType, b.courtType) && Objects.equals(a.district, b.district)
                    && Objects.equals(a.imagePath, b.imagePath);
        }
    };

    private final Listener listener;

    public OwnerCourtAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_owner_court, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(getItem(position));
    }

    class Holder extends RecyclerView.ViewHolder {
        final CourtCover cover;
        final TextView name;
        final TextView meta;
        final TextView price;
        final TextView closedPill;
        final MaterialSwitch openSwitch;
        Court item;

        Holder(View v) {
            super(v);
            cover = v.findViewById(R.id.cover);
            name = v.findViewById(R.id.name);
            meta = v.findViewById(R.id.meta);
            price = v.findViewById(R.id.price);
            closedPill = v.findViewById(R.id.closedPill);
            openSwitch = v.findViewById(R.id.openSwitch);
            v.setOnClickListener(x -> listener.onEdit(item));
            v.findViewById(R.id.editButton).setOnClickListener(x -> listener.onEdit(item));
            v.findViewById(R.id.qrButton).setOnClickListener(x -> listener.onQr(item));
        }

        void bind(Court c) {
            item = c;
            Context ctx = itemView.getContext();
            cover.setCourt(c);
            name.setText(c.name);
            meta.setText(ctx.getString(R.string.owner_court_meta, ctx.getString(c.sport.labelRes),
                    c.courtType, c.district));
            price.setText(ctx.getString(R.string.owner_court_price,
                    MoneyFormat.compact(c.priceNormal), MoneyFormat.compact(c.pricePeak)));
            closedPill.setVisibility(c.open ? View.GONE : View.VISIBLE);
            float dim = c.open ? 1f : 0.55f;
            cover.setAlpha(dim);
            name.setAlpha(c.open ? 1f : 0.7f);

            openSwitch.setOnCheckedChangeListener(null);
            openSwitch.setChecked(c.open);
            openSwitch.setContentDescription(ctx.getString(R.string.court_open_switch_desc, c.name));
            openSwitch.setOnCheckedChangeListener((b, checked) -> {
                if (item != null && checked != item.open) listener.onToggleOpen(item, checked);
            });
        }
    }
}
