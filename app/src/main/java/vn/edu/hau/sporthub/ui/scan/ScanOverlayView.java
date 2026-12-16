package vn.edu.hau.sporthub.ui.scan;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import vn.edu.hau.sporthub.R;

/** Lớp phủ màn quét: làm tối xung quanh, chừa khung vuông bo góc, 4 góc sáng và vạch quét chạy lên xuống. */
public class ScanOverlayView extends View {
    /** Tâm khung nằm ở 42% chiều cao (cao hơn giữa một chút, chừa chỗ cho chữ hướng dẫn). */
    private static final float CENTER_Y = 0.42f;
    private static final float SIDE_RATIO = 0.68f;
    private static final float MAX_SIDE_DP = 280f;

    private final float dp;
    private final Paint scrim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corner = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path scrimPath = new Path();
    private final RectF frame = new RectF();
    private final int lineColor;
    private ValueAnimator animator;
    private float progress;
    private boolean scanning = true;

    public ScanOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        scrim.setColor(0x99000000);
        corner.setColor(Color.WHITE);
        corner.setStyle(Paint.Style.STROKE);
        corner.setStrokeWidth(4 * dp);
        corner.setStrokeCap(Paint.Cap.ROUND);
        lineColor = ContextCompat.getColor(context, R.color.sh_scan_line);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Khung quét theo toạ độ của view. */
    public RectF frame() {
        return frame;
    }

    /** Bật/tắt vạch quét (tắt khi đang hiện kết quả hoặc chưa có quyền camera). */
    public void setScanning(boolean on) {
        if (scanning == on) {
            return;
        }
        scanning = on;
        if (on) {
            start();
        } else {
            stop();
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float side = Math.min(w * SIDE_RATIO, MAX_SIDE_DP * dp);
        float cx = w / 2f;
        float cy = h * CENTER_Y;
        frame.set(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2);
        float r = 24 * dp;
        scrimPath.reset();
        scrimPath.setFillType(Path.FillType.EVEN_ODD);
        scrimPath.addRect(0, 0, w, h, Path.Direction.CW);
        scrimPath.addRoundRect(frame, r, r, Path.Direction.CW);
        line.setShader(new LinearGradient(frame.left, 0, frame.right, 0,
                new int[]{Color.TRANSPARENT, lineColor, Color.TRANSPARENT}, null, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (scanning) {
            start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    private void start() {
        if (animator != null || !isAttachedToWindow()) {
            return;
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(2200);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private void stop() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawPath(scrimPath, scrim);
        float len = 28 * dp;
        float r = 24 * dp;
        float l = frame.left;
        float t = frame.top;
        float rt = frame.right;
        float b = frame.bottom;
        // 4 góc dạng chữ L bo tròn theo khung
        drawCorner(c, l, t + len, l, t + r, l + r, t, l + len, t, l, t);
        drawCorner(c, rt - len, t, rt - r, t, rt, t + r, rt, t + len, rt, t);
        drawCorner(c, rt, b - len, rt, b - r, rt - r, b, rt - len, b, rt, b);
        drawCorner(c, l + len, b, l + r, b, l, b - r, l, b - len, l, b);
        if (scanning) {
            float inset = 16 * dp;
            float y = t + inset + (frame.height() - 2 * inset) * progress;
            c.drawRoundRect(l + inset, y - 1.5f * dp, rt - inset, y + 1.5f * dp, dp, dp, line);
        }
    }

    private final Path cornerPath = new Path();

    private void drawCorner(Canvas c, float x0, float y0, float x1, float y1,
                            float x2, float y2, float x3, float y3, float cx, float cy) {
        cornerPath.reset();
        cornerPath.moveTo(x0, y0);
        cornerPath.lineTo(x1, y1);
        cornerPath.quadTo(cx, cy, x2, y2);
        cornerPath.lineTo(x3, y3);
        c.drawPath(cornerPath, corner);
    }
}
