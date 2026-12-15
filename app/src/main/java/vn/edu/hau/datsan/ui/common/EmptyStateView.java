package vn.edu.hau.datsan.ui.common;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.google.android.material.button.MaterialButton;

import vn.edu.hau.datsan.R;

/** Trạng thái rỗng: biểu tượng trong vòng tròn, tiêu đề, lời nhắn và (tuỳ chọn) một nút. */
public class EmptyStateView extends LinearLayout {
    private final ImageView icon;
    private final TextView title;
    private final TextView message;
    private final MaterialButton action;

    public EmptyStateView(Context context) {
        this(context, null);
    }

    public EmptyStateView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        LayoutInflater.from(context).inflate(R.layout.view_empty_state, this, true);
        icon = findViewById(R.id.emptyIcon);
        title = findViewById(R.id.emptyTitle);
        message = findViewById(R.id.emptyMessage);
        action = findViewById(R.id.emptyAction);
    }

    public void set(@DrawableRes int iconRes, @StringRes int titleRes, @StringRes int messageRes) {
        icon.setImageResource(iconRes);
        title.setText(titleRes);
        message.setText(messageRes);
    }

    /** labelRes = 0 thì ẩn nút. */
    public void setAction(@StringRes int labelRes, View.OnClickListener onClick) {
        if (labelRes == 0) {
            action.setVisibility(GONE);
            return;
        }
        action.setText(labelRes);
        action.setOnClickListener(onClick);
        action.setVisibility(VISIBLE);
    }

    /** Hiện với hiệu ứng mờ dần + trượt nhẹ lên. */
    public void reveal(boolean show) {
        if (show == (getVisibility() == VISIBLE)) return;
        animate().cancel();
        if (show) {
            setAlpha(0f);
            setTranslationY(getResources().getDisplayMetrics().density * 12);
            setVisibility(VISIBLE);
            animate().alpha(1f).translationY(0f).setDuration(220).start();
        } else {
            setVisibility(GONE);
        }
    }
}
