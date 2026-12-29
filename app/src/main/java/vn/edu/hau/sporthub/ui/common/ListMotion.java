package vn.edu.hau.sporthub.ui.common;

import android.view.animation.AnimationUtils;

import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import vn.edu.hau.sporthub.R;

/**
 * Hiệu ứng các thẻ hiện lần lượt (rõ dần, trượt lên) khi danh sách vừa có dữ liệu lần đầu, hoặc khi người
 * dùng đổi bộ lọc / tab. Cập nhật realtime sau đó (một lượt vừa đổi trạng thái) không chạy lại hiệu ứng,
 * để danh sách không "nhảy" mỗi lần dữ liệu đổi.
 */
public final class ListMotion {
    private final RecyclerView list;
    private boolean pending = true;

    public ListMotion(RecyclerView list) {
        this.list = list;
        list.setLayoutAnimation(AnimationUtils.loadLayoutAnimation(list.getContext(), R.anim.list_enter));
    }

    /** Lần submit tới (có dữ liệu) sẽ chạy hiệu ứng: gọi khi đổi tab hoặc đổi bộ lọc. */
    public void replayNext() {
        pending = true;
    }

    /**
     * Thay cho adapter.submitList(items). ListAdapter so sánh danh sách ở luồng nền, nên chỉ hẹn hiệu ứng sau khi
     * danh sách mới đã vào adapter (commitCallback), nếu không hiệu ứng có thể chạy trên danh sách cũ còn rỗng.
     */
    public <T> void submit(ListAdapter<T, ?> adapter, List<T> items) {
        boolean animate = pending && items != null && !items.isEmpty();
        if (animate) {
            pending = false;
        }
        adapter.submitList(items, animate ? list::scheduleLayoutAnimation : null);
    }
}
