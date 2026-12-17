package vn.edu.hau.sporthub.ui.common;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

import com.google.android.material.color.MaterialColors;

import java.util.Arrays;
import java.util.function.LongFunction;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.util.ChartScale;

/**
 * Biểu đồ cột vẽ bằng Canvas (lấy lại từ app cũ). Cột cao nhất tô màu nhấn của theme, cột khác màu dịu;
 * nhãn trục của cột "hôm nay" in đậm; cột mọc lên trong 600ms khi đổi dữ liệu; chạm (hoặc kéo ngang) lên cột
 * để xem giá trị, định dạng bằng hàm truyền vào (tiền rút gọn cho doanh thu, số thường cho lượt đặt).
 */
public class RevenueBarChartView extends View {
    private static final long GROW_MS = 600;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final float[] radii = new float[8];

    private final int colorHighlight;
    private final int colorBar;
    private final int colorLabel;
    private final int colorLabelStrong;

    private long[] values = new long[0];
    private String[] labels = new String[0];
    private int highlight = -1;
    private int strong = -1;
    private LongFunction<String> tipFormat = String::valueOf;
    private int selected = -1;
    private long scaleMax = 1;
    private float progress = 1f;
    private ValueAnimator animator;

    public RevenueBarChartView(Context context) {
        this(context, null);
    }

    public RevenueBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        colorHighlight = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary);
        colorBar = ContextCompat.getColor(context, R.color.sh_chart_bar);
        colorLabel = ContextCompat.getColor(context, R.color.sh_text_tertiary);
        colorLabelStrong = ContextCompat.getColor(context, R.color.sh_text);
        labelPaint.setTextSize(sp(11));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        tipPaint.setColor(ContextCompat.getColor(context, R.color.sh_text));
        tipTextPaint.setColor(ContextCompat.getColor(context, R.color.sh_bg));
        tipTextPaint.setTextSize(sp(12));
        tipTextPaint.setFakeBoldText(true);
        tipTextPaint.setTextAlign(Paint.Align.CENTER);
        basePaint.setColor(ContextCompat.getColor(context, R.color.sh_divider));
        basePaint.setStrokeWidth(dp(1));
    }

    /**
     * Đặt dữ liệu. {@code highlightIndex}: cột tô màu nhấn (-1 nếu không có); {@code strongIndex}: cột có nhãn
     * trục in đậm (hôm nay); {@code tip}: cách viết giá trị khi chạm vào cột.
     */
    public void setData(long[] values, String[] labels, int highlightIndex, int strongIndex, LongFunction<String> tip) {
        if (Arrays.equals(values, this.values) && Arrays.equals(labels, this.labels)
                && highlightIndex == highlight && strongIndex == strong) {
            this.tipFormat = tip; // dữ liệu không đổi (realtime báo lượt khác, onResume): không chạy lại hiệu ứng
            invalidate();
            return;
        }
        this.values = values.clone();
        this.labels = labels.clone();
        this.highlight = highlightIndex;
        this.strong = strongIndex;
        this.tipFormat = tip;
        this.selected = -1;
        long max = 0;
        for (long v : values) {
            max = Math.max(max, v);
        }
        scaleMax = ChartScale.niceMax(max);
        if (animator != null) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(GROW_MS);
        animator.setInterpolator(new FastOutSlowInInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        progress = 0f;
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
        }
        progress = 1f;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = resolveSize(Math.round(dp(200)), heightSpec);
        setMeasuredDimension(w, h);
    }

    private float chartTop() {
        return getPaddingTop() + dp(30); // chỗ cho nhãn số tiền
    }

    private float chartBottom() {
        return getHeight() - getPaddingBottom() - dp(20); // chỗ cho nhãn trục
    }

    private float slot() {
        return values.length == 0 ? 0 : (getWidth() - getPaddingLeft() - getPaddingRight()) / (float) values.length;
    }

    @Override
    protected void onDraw(Canvas c) {
        int n = values.length;
        if (n == 0) {
            return;
        }
        float top = chartTop();
        float bottom = chartBottom();
        float slot = slot();
        float barW = Math.min(slot * (n > 12 ? 0.62f : 0.56f), dp(36));
        float r = Math.min(barW / 2f, dp(6));
        radii[0] = radii[1] = radii[2] = radii[3] = r;

        c.drawLine(getPaddingLeft(), bottom + dp(0.5f), getWidth() - getPaddingRight(), bottom + dp(0.5f), basePaint);
        for (int i = 0; i < n; i++) {
            float cx = getPaddingLeft() + slot * (i + 0.5f);
            float full = (bottom - top) * values[i] / (float) scaleMax;
            float h = Math.max(values[i] > 0 ? dp(4) : dp(2), full * progress);
            rect.set(cx - barW / 2f, bottom - h, cx + barW / 2f, bottom);
            barPaint.setColor(i == highlight ? colorHighlight : colorBar);
            barPaint.setAlpha(selected >= 0 && i != selected ? 140 : 255);
            path.reset();
            path.addRoundRect(rect, radii, Path.Direction.CW);
            c.drawPath(path, barPaint);

            String label = i < labels.length ? labels[i] : "";
            if (!label.isEmpty()) {
                boolean bold = i == strong || i == selected;
                labelPaint.setColor(bold || i == highlight ? colorLabelStrong : colorLabel);
                labelPaint.setFakeBoldText(bold);
                c.drawText(label, cx, bottom + dp(15), labelPaint);
            }
        }
        if (selected >= 0 && selected < n) {
            drawTip(c, selected, top, bottom, slot);
        }
    }

    private void drawTip(Canvas c, int i, float top, float bottom, float slot) {
        String text = tipFormat.apply(values[i]);
        float cx = getPaddingLeft() + slot * (i + 0.5f);
        float barTop = bottom - Math.max(dp(2), (bottom - top) * values[i] / (float) scaleMax * progress);
        float w = tipTextPaint.measureText(text) + dp(16);
        float h = dp(24);
        float left = Math.max(getPaddingLeft(), Math.min(cx - w / 2f, getWidth() - getPaddingRight() - w));
        float tipBottom = Math.max(barTop - dp(6), getPaddingTop() + h);
        rect.set(left, tipBottom - h, left + w, tipBottom);
        c.drawRoundRect(rect, dp(8), dp(8), tipPaint);
        Paint.FontMetrics fm = tipTextPaint.getFontMetrics();
        c.drawText(text, rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) / 2f, tipTextPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (values.length == 0) {
            return false;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                // fall through
            case MotionEvent.ACTION_MOVE: {
                int i = (int) ((e.getX() - getPaddingLeft()) / slot());
                i = Math.max(0, Math.min(values.length - 1, i));
                if (i != selected) {
                    selected = i;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                performClick();
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
