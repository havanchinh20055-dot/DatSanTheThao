package vn.edu.hau.datsan.ui.common;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import java.io.File;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.model.Sport;

/**
 * Bìa của sân: ảnh chủ sân chọn, hoặc bìa minh họa (dải màu theo môn + hình vẽ của môn:
 * một hình lớn mờ ở góc và một hình rõ ở giữa).
 */
public class CourtCover extends ViewGroup {
    private static final float ICON_RATIO = 0.40f;
    private static final float WATERMARK_RATIO = 1.25f;
    private static final float SMALL_ICON_RATIO = 0.58f;
    private static final int SMALL_DP = 80;

    private final ImageView watermark;
    private final ImageView icon;
    private final ImageView photo;

    public CourtCover(Context context) {
        this(context, null);
    }

    public CourtCover(Context context, AttributeSet attrs) {
        super(context, attrs);
        int tint = ContextCompat.getColor(context, R.color.ds_cover_icon);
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
        if (isInEditMode()) setSport(Sport.FOOTBALL);
    }

    public void setCourt(Court court) {
        setSport(court.sport);
        Bitmap bmp = court.imagePath == null ? null : decode(court.imagePath);
        photo.setImageBitmap(bmp);
        photo.setVisibility(bmp == null ? GONE : VISIBLE);
    }

    public void setSport(Sport sport) {
        Context ctx = getContext();
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{
                ContextCompat.getColor(ctx, sport.coverStartColor),
                ContextCompat.getColor(ctx, sport.coverEndColor)});
        setBackground(bg);
        watermark.setImageResource(sport.iconRes);
        icon.setImageResource(sport.iconRes);
    }

    /** Đọc ảnh đã thu nhỏ để không tốn bộ nhớ (ảnh bìa không cần quá 1080px). */
    private static Bitmap decode(String path) {
        if (!new File(path).exists()) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        int sample = 1;
        while (o.outWidth / (sample * 2) >= 1080) sample *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, o);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        // Bìa nhỏ (ví dụ trên vé): bỏ hình mờ, phóng to hình chính cho dễ nhìn.
        boolean small = h < getResources().getDisplayMetrics().density * SMALL_DP;
        watermark.setVisibility(small ? GONE : VISIBLE);
        int s = (int) (h * (small ? SMALL_ICON_RATIO : ICON_RATIO));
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
