package vn.edu.hau.datsan.ui.player;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Objects;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.ui.common.CourtCover;
import vn.edu.hau.datsan.util.MoneyFormat;

/** Thẻ sân dùng ở Trang chủ và Yêu thích. */
public class CourtAdapter extends ListAdapter<CourtAdapter.Item, CourtAdapter.Holder> {
    private static final String PAYLOAD_FAV = "fav";

    /** Dữ liệu một thẻ: sân + số khung còn trống hôm nay + đã yêu thích chưa. */
    public static final class Item {
        public final Court court;
        public final int freeSlots;
        public final boolean favorite;

        public Item(Court court, int freeSlots, boolean favorite) {
            this.court = court;
            this.freeSlots = freeSlots;
            this.favorite = favorite;
        }

        Item withFavorite(boolean fav) {
            return new Item(court, freeSlots, fav);
        }

        boolean sameExceptFavorite(Item o) {
            Court a = court;
            Court b = o.court;
            return freeSlots == o.freeSlots && a.open == b.open && a.priceNormal == b.priceNormal
                    && Double.compare(a.rating, b.rating) == 0 && a.sport == b.sport
                    && Objects.equals(a.name, b.name) && Objects.equals(a.fullAddress(), b.fullAddress())
                    && Objects.equals(a.imagePath, b.imagePath);
        }
    }

    public interface Listener {
        /** {@code card} là thẻ được bấm, dùng làm phần tử chung cho hiệu ứng mở chi tiết. */
        void onOpen(Court court, View card);

        void onToggleFavorite(Item item);
    }

    private final Listener listener;

    public CourtAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    /** Cập nhật trái tim của một sân mà không vẽ lại cả thẻ. */
    public void setFavorite(long courtId, boolean favorite) {
        List<Item> cur = new java.util.ArrayList<>(getCurrentList());
        for (int i = 0; i < cur.size(); i++) {
            if (cur.get(i).court.id == courtId) {
                cur.set(i, cur.get(i).withFavorite(favorite));
                submitList(cur);
                return;
            }
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_court, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(getItem(position));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position, @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_FAV)) {
            h.item = getItem(position);
            h.bindFavorite(true);
        } else {
            super.onBindViewHolder(h, position, payloads);
        }
    }

    class Holder extends RecyclerView.ViewHolder {
        final CourtCover cover;
        final TextView rating;
        final MaterialButton fav;
        final TextView name;
        final TextView address;
        final TextView price;
        final TextView slots;
        Item item;

        Holder(View v) {
            super(v);
            cover = v.findViewById(R.id.cover);
            rating = v.findViewById(R.id.rating);
            fav = v.findViewById(R.id.favButton);
            name = v.findViewById(R.id.name);
            address = v.findViewById(R.id.address);
            price = v.findViewById(R.id.price);
            slots = v.findViewById(R.id.slots);
            v.setOnClickListener(x -> {
                if (item != null) listener.onOpen(item.court, v);
            });
            fav.setOnClickListener(x -> {
                if (item == null) return;
                x.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
                listener.onToggleFavorite(item);
            });
        }

        void bind(Item it) {
            item = it;
            Court c = it.court;
            itemView.setTransitionName(CourtDetailActivity.transitionName(c.id));
            Context ctx = itemView.getContext();
            cover.setCourt(c);
            rating.setText(c.hasRatings() ? ctx.getString(R.string.rating_short, c.rating)
                    : ctx.getString(R.string.rating_new));
            name.setText(c.name);
            address.setText(c.fullAddress());
            price.setText(priceText(ctx, c.priceNormal));
            if (!c.open) {
                pill(slots, R.string.court_closed, R.color.ds_bad_bg, R.color.ds_bad_fg);
            } else if (it.freeSlots > 0) {
                slots.setText(ctx.getString(R.string.slots_free, it.freeSlots));
                tint(slots, R.color.ds_ok_bg, R.color.ds_ok_fg);
            } else {
                pill(slots, R.string.slots_full, R.color.ds_wait_bg, R.color.ds_wait_fg);
            }
            float dim = c.open ? 1f : 0.5f;
            cover.setAlpha(c.open ? 1f : 0.45f);
            name.setAlpha(dim);
            address.setAlpha(dim);
            price.setAlpha(dim);
            itemView.setContentDescription(c.name + ", " + c.fullAddress() + ", " + slots.getText());
            bindFavorite(false);
        }

        void bindFavorite(boolean animate) {
            Context ctx = itemView.getContext();
            boolean on = item.favorite;
            fav.setIconResource(on ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
            fav.setIconTint(ColorStateList.valueOf(ContextCompat.getColor(ctx,
                    on ? R.color.ds_heart : R.color.ds_overlay_icon)));
            fav.setContentDescription(ctx.getString(on ? R.string.fav_remove : R.string.fav_add));
            if (animate) pop(fav);
        }

        private void pill(TextView v, int textRes, int bg, int fg) {
            v.setText(textRes);
            tint(v, bg, fg);
        }

        private void tint(TextView v, int bg, int fg) {
            Context ctx = v.getContext();
            v.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bg)));
            v.setTextColor(ContextCompat.getColor(ctx, fg));
        }
    }

    /** "250.000đ /giờ" – giá đậm, "/giờ" nhỏ và nhạt. */
    static CharSequence priceText(Context ctx, int price) {
        SpannableStringBuilder sb = new SpannableStringBuilder(MoneyFormat.full(price));
        int start = sb.length();
        sb.append(' ').append(ctx.getString(R.string.per_hour));
        sb.setSpan(new RelativeSizeSpan(0.8f), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(ctx, R.color.ds_text_tertiary)),
                start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    /** Nảy nhẹ khi bấm yêu thích. */
    static void pop(View v) {
        v.animate().cancel();
        v.setScaleX(0.7f);
        v.setScaleY(0.7f);
        v.animate().scaleX(1f).scaleY(1f).setDuration(320)
                .setInterpolator(new OvershootInterpolator(3f)).start();
    }

    private static final DiffUtil.ItemCallback<Item> DIFF = new DiffUtil.ItemCallback<Item>() {
        @Override
        public boolean areItemsTheSame(@NonNull Item a, @NonNull Item b) {
            return a.court.id == b.court.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Item a, @NonNull Item b) {
            return a.favorite == b.favorite && a.sameExceptFavorite(b);
        }

        @Override
        public Object getChangePayload(@NonNull Item a, @NonNull Item b) {
            return a.sameExceptFavorite(b) ? PAYLOAD_FAV : null;
        }
    };
}
