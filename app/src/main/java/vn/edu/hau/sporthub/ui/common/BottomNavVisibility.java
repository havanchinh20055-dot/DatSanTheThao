package vn.edu.hau.sporthub.ui.common;

import android.view.View;

import androidx.navigation.NavController;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.HashSet;
import java.util.Set;

/** Chỉ hiện thanh tab dưới ở các màn tab; màn con (chi tiết, form) ẩn đi để rộng chỗ. */
public final class BottomNavVisibility {
    private BottomNavVisibility() {
    }

    public static void bind(NavController nav, BottomNavigationView bar) {
        Set<Integer> tabs = new HashSet<>();
        for (int i = 0; i < bar.getMenu().size(); i++) {
            tabs.add(bar.getMenu().getItem(i).getItemId());
        }
        nav.addOnDestinationChangedListener((controller, destination, args) ->
                bar.setVisibility(tabs.contains(destination.getId()) ? View.VISIBLE : View.GONE));
    }
}
