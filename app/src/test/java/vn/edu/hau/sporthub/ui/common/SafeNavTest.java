package vn.edu.hau.sporthub.ui.common;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.navigation.NavDestination;

import org.junit.Test;

public class SafeNavTest {
    @Test
    public void secondTapIsIgnoredOnceNavigationLeftTheList() {
        NavDestination list = new NavDestination("fragment");
        list.setId(1);
        NavDestination editor = new NavDestination("fragment");
        editor.setId(2);

        assertTrue(SafeNav.isAt(list, 1));    // lần bấm đầu: còn ở danh sách
        assertFalse(SafeNav.isAt(editor, 1)); // lần bấm thứ hai: đã sang màn khác, bỏ qua
        assertFalse(SafeNav.isAt(null, 1));
    }
}
