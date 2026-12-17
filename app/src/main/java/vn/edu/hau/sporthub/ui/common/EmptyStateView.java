package vn.edu.hau.sporthub.ui.common;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import vn.edu.hau.sporthub.databinding.ViewEmptyStateBinding;

/** Trạng thái rỗng dùng chung: biểu tượng trong vòng tròn, tiêu đề, lời nhắn và (tuỳ chọn) một nút. */
public class EmptyStateView extends LinearLayout {
    private final ViewEmptyStateBinding binding;

    public EmptyStateView(Context context) {
        this(context, null);
    }

    public EmptyStateView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        // view_empty_state.xml dùng thẻ <merge>: các view con được gắn thẳng vào LinearLayout này
        binding = ViewEmptyStateBinding.inflate(LayoutInflater.from(context), this);
    }

    /** messageRes = 0 thì ẩn dòng mô tả. */
    public void set(@DrawableRes int iconRes, @StringRes int titleRes, @StringRes int messageRes) {
        binding.emptyIcon.setImageResource(iconRes);
        binding.emptyTitle.setText(titleRes);
        binding.emptyMessage.setVisibility(messageRes == 0 ? GONE : VISIBLE);
        if (messageRes != 0) {
            binding.emptyMessage.setText(messageRes);
        }
    }

    /** labelRes = 0 thì ẩn nút. */
    public void setAction(@StringRes int labelRes, @Nullable View.OnClickListener onClick) {
        if (labelRes == 0) {
            binding.emptyAction.setVisibility(GONE);
            return;
        }
        binding.emptyAction.setText(labelRes);
        binding.emptyAction.setOnClickListener(onClick);
        binding.emptyAction.setVisibility(VISIBLE);
    }
}
