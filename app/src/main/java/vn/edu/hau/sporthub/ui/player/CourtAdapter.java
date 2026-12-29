package vn.edu.hau.sporthub.ui.player;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.function.Consumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.ItemCourtBinding;
import vn.edu.hau.sporthub.ui.owner.OwnerCourtAdapter;
import vn.edu.hau.sporthub.util.MoneyFormat;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Thẻ sân lớn ở Trang chủ người chơi. Dùng chung DiffUtil với danh sách của chủ sân. */
public class CourtAdapter extends ListAdapter<Court, CourtAdapter.Holder> {
    private final Consumer<Court> onClick;

    public CourtAdapter(Consumer<Court> onClick) {
        super(OwnerCourtAdapter.DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemCourtBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Court c = getItem(position);
        Context ctx = h.b.getRoot().getContext();
        Sport sport = c.sportEnum();
        h.b.cover.setSport(sport);
        h.b.cover.setImageUrl(c.imageUrl);
        h.b.sport.setText(sport == null ? "" : ctx.getString(sport.labelRes));
        h.b.name.setText(c.name);
        h.b.address.setText(c.address);
        h.b.price.setText(priceText(ctx, c.pricePerHour));
        h.b.hours.setText(ctx.getString(R.string.court_hours_range,
                TimeUtils.formatMinute(c.openMinute), TimeUtils.formatMinute(c.closeMinute)));
        h.b.card.setOnClickListener(v -> onClick.accept(c));
    }

    /** "90.000đ/giờ": số tiền giữ màu nhấn, phần "/giờ" nhỏ và nhạt hơn để giá dễ đọc lướt. */
    static CharSequence priceText(Context ctx, long pricePerHour) {
        String money = MoneyFormat.full(pricePerHour);
        String full = ctx.getString(R.string.court_price_per_hour, money);
        int i = full.indexOf(money);
        if (i < 0) {
            return full;
        }
        SpannableString s = new SpannableString(full);
        int color = ContextCompat.getColor(ctx, R.color.sh_text_tertiary);
        if (i > 0) {
            s.setSpan(new ForegroundColorSpan(color), 0, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            s.setSpan(new RelativeSizeSpan(0.85f), 0, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        int end = i + money.length();
        if (end < full.length()) {
            s.setSpan(new ForegroundColorSpan(color), end, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            s.setSpan(new RelativeSizeSpan(0.85f), end, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return s;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemCourtBinding b;

        Holder(ItemCourtBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
