package vn.edu.hau.sporthub.ui.common;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Sport;

/**
 * Bìa của sân: ảnh từ imageUrl (tải bằng Glide), hoặc bìa minh họa theo môn (dải màu + hình vẽ
 * của môn: một hình lớn mờ ở góc và một hình rõ ở giữa). Ảnh lỗi hoặc mất mạng thì giữ bìa minh họa.
 */
public class CourtCover extends ViewGroup {
    private static final float ICON_RATIO = 0.40f;
    private static final float WATERMARK_RATIO = 1.25f;
    private static final float SMALL_ICON_RATIO = 0.58f;
    private static final int SMALL_DP = 80;

    private final ImageView watermark;
    private final ImageView icon;
    private final ImageView photo;
    @Nullable
    private String loadedUrl;

    public CourtCover(Context context) {
        this(context, null);
    }

    public CourtCover(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        int tint = ContextCompat.getColor(context, R.color.sh_cover_icon);
        watermark = new ImageView(context);
        watermark.setColorFilter(tint);
        watermark.setAlpha(0.13f);
        watermark.setRotation(-14f);
        icon = new ImageView(context);
        icon.setColorFilter(tint);
        icon.setAlpha(0.95f);
        photo = new ImageView(context);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setVisibility(GONE);
        addView(watermark);
        addView(icon);
        addView(photo);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setSport(Sport.FOOTBALL);
    }

    public void setSport(@Nullable Sport sport) {
        Sport s = sport == null ? Sport.FOOTBALL : sport;
        Context ctx = getContext();
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{
                ContextCompat.getColor(ctx, s.coverStart), ContextCompat.getColor(ctx, s.coverEnd)});
        setBackground(bg);
        watermark.setImageResource(s.iconRes);
        icon.setImageResource(s.iconRes);
    }

    /** Rỗng/null: chỉ bìa minh họa. Có URL: tải ảnh, lỗi thì ẩn ảnh để lộ bìa minh họa bên dưới. */
    public void setImageUrl(@Nullable String url) {
        String u = url == null ? "" : url.trim();
        if (u.equals(loadedUrl)) {
            return; // tránh tải lại khi danh sách cập nhật mà ảnh không đổi
        }
        loadedUrl = u;
        Glide.with(photo).clear(photo);
        if (u.isEmpty()) {
            photo.setVisibility(GONE);
            return;
        }
        photo.setVisibility(VISIBLE);
        Glide.with(photo).load(u).centerCrop()
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model,
                                                @NonNull Target<Drawable> target, boolean isFirstResource) {
                        photo.setVisibility(GONE);
                        return true;
                    }

                    @Override
                    public boolean onResourceReady(@NonNull Drawable resource, @NonNull Object model,
                                                   Target<Drawable> target, @NonNull DataSource dataSource,
                                                   boolean isFirstResource) {
                        return false;
                    }
                })
                .into(photo);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        // Bìa nhỏ (trong thẻ danh sách): bỏ hình mờ, phóng to hình chính cho dễ nhìn.
        boolean small = h < getResources().getDisplayMetrics().density * SMALL_DP;
        watermark.setVisibility(small ? GONE : VISIBLE);
        int s = (int) (Math.min(w, h) * (small ? SMALL_ICON_RATIO : ICON_RATIO));
        int b = (int) (h * WATERMARK_RATIO);
        exact(icon, s, s);
        exact(watermark, b, b);
        exact(photo, w, h);
    }

    private static void exact(View v, int w, int h) {
        v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l;
        int h = b - t;
        int s = icon.getMeasuredWidth();
        icon.layout((w - s) / 2, (h - s) / 2, (w + s) / 2, (h + s) / 2);
        int m = watermark.getMeasuredWidth();
        int x = w - (int) (m * 0.72f);
        int y = h - (int) (m * 0.62f);
        watermark.layout(x, y, x + m, y + m);
        photo.layout(0, 0, w, h);
    }
}
