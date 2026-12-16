package vn.edu.hau.datsan.ui.common;

import androidx.annotation.IdRes;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import java.util.function.Supplier;

/** Đổi tab bằng show/hide để mỗi tab giữ nguyên vị trí cuộn và trạng thái. */
public class TabSwitcher {
    private final FragmentManager fm;
    private final int containerId;
    private String current;

    public TabSwitcher(FragmentManager fm, @IdRes int containerId) {
        this.fm = fm;
        this.containerId = containerId;
        for (Fragment f : fm.getFragments()) {
            if (!f.isHidden()) current = f.getTag();
        }
    }

    public void show(String tag, Supplier<Fragment> factory) {
        if (tag.equals(current) && fm.findFragmentByTag(tag) != null) return;
        FragmentTransaction tx = fm.beginTransaction().setReorderingAllowed(true)
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);
        Fragment old = current == null ? null : fm.findFragmentByTag(current);
        if (old != null) tx.hide(old);
        Fragment f = fm.findFragmentByTag(tag);
        if (f == null) {
            tx.add(containerId, factory.get(), tag);
        } else {
            tx.show(f);
        }
        // commitNow: thực hiện ngay, để lần gọi kế tiếp tìm thấy fragment vừa thêm
        // (commit() bất đồng bộ từng làm tab bị thêm hai lần).
        tx.commitNow();
        current = tag;
    }

    public Fragment currentFragment() {
        return current == null ? null : fm.findFragmentByTag(current);
    }
}
