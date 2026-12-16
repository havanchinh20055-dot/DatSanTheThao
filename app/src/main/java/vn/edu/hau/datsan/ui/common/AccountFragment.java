package vn.edu.hau.datsan.ui.common;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;
import vn.edu.hau.datsan.util.ThemeManager;

/** Trang Tài khoản dùng chung cho người chơi và chủ sân. */
public class AccountFragment extends Fragment {
    private User user;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.fragment_account, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        EdgeInsets.padSystemBars(view.findViewById(R.id.content), true, false);
        TabLayout themeTabs = view.findViewById(R.id.themeTabs);
        // Thứ tự tab trùng thứ tự enum: Theo hệ thống, Sáng, Tối.
        themeTabs.selectTab(themeTabs.getTabAt(ThemeManager.get(requireContext()).ordinal()));
        themeTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                ThemeManager.Mode mode = ThemeManager.Mode.values()[tab.getPosition()];
                // Đợi hiệu ứng trượt xong rồi mới đổi giao diện (Activity sẽ được tạo lại).
                themeTabs.postDelayed(() -> {
                    if (isAdded() && mode != ThemeManager.get(requireContext())) {
                        ThemeManager.set(requireContext(), mode);
                    }
                }, 220);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        LinearLayout actions = view.findViewById(R.id.actions);
        addAction(actions, R.drawable.ic_edit, R.string.acc_edit_profile, () -> showSheet(new EditProfileSheet(),
                EditProfileSheet.TAG));
        addAction(actions, R.drawable.ic_key, R.string.acc_change_password, () -> showSheet(new ChangePasswordSheet(),
                ChangePasswordSheet.TAG));
        getChildFragmentManager().setFragmentResultListener(AccountSheet.REQUEST, getViewLifecycleOwner(),
                (key, result) -> {
                    bind(requireView());
                    String msg = result.getString(AccountSheet.KEY_MESSAGE);
                    if (msg != null) {
                        Snackbar.make(requireView(), msg, Snackbar.LENGTH_SHORT)
                                .setAnchorView(requireActivity().findViewById(R.id.bottomNav)).show();
                    }
                });
        view.findViewById(R.id.logoutButton).setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.logout_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (d, w) -> {
                    new SessionManager(requireContext()).logout();
                    Navigator.openLogin(requireActivity());
                })
                .show());
        bind(view);
    }

    private void addAction(LinearLayout box, int icon, int title, Runnable onClick) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_account_action, box, false);
        ((ImageView) row.findViewById(R.id.icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.title)).setText(title);
        row.setOnClickListener(x -> onClick.run());
        box.addView(row);
    }

    private void showSheet(DialogFragment sheet, String tag) {
        if (getChildFragmentManager().findFragmentByTag(tag) == null) sheet.show(getChildFragmentManager(), tag);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden && getView() != null) bind(getView());
    }

    private void bind(View view) {
        user = ServiceLocator.users().findById(new SessionManager(requireContext()).userId());
        if (user == null) return;
        ((TextView) view.findViewById(R.id.avatar)).setText(initial(user));
        ((TextView) view.findViewById(R.id.name)).setText(user.fullName);
        ((TextView) view.findViewById(R.id.contact)).setText(user.phone + " · " + user.email);
        ((TextView) view.findViewById(R.id.role)).setText(user.role == Role.OWNER
                ? R.string.role_owner : R.string.role_player);
    }

    /** Chữ cái đầu của tên gọi, dùng cho ảnh đại diện. */
    public static String initial(User u) {
        String s = u.shortName();
        return s.isEmpty() ? "?" : s.substring(0, 1).toUpperCase();
    }
}
