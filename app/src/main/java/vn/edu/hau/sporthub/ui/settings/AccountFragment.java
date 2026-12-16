package vn.edu.hau.sporthub.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.tabs.TabLayout;

import vn.edu.hau.sporthub.BuildConfig;
import vn.edu.hau.sporthub.databinding.FragmentAccountBinding;
import vn.edu.hau.sporthub.ui.owner.OwnerActivity;
import vn.edu.hau.sporthub.ui.player.PlayerActivity;
import vn.edu.hau.sporthub.util.ThemeManager;

/** Tab Tài khoản dùng chung cho người chơi và chủ sân. Giai đoạn 0: chỉ có chọn giao diện. */
public class AccountFragment extends Fragment {

    /** Chờ hiệu ứng trượt của tab chạy xong rồi mới đổi giao diện (Activity sẽ được tạo lại). */
    private static final long THEME_SWITCH_DELAY_MS = 220;

    private FragmentAccountBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAccountBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setUpThemeTabs();

        // Nút tạm, chỉ có ở bản debug: xem giao diện chủ sân khi chưa có đăng nhập theo vai trò (giai đoạn 1 xoá)
        if (BuildConfig.DEBUG && requireActivity() instanceof PlayerActivity) {
            binding.debugOpenOwner.setVisibility(View.VISIBLE);
            binding.debugOpenOwner.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), OwnerActivity.class)));
        }
    }

    private void setUpThemeTabs() {
        TabLayout tabs = binding.themeTabs;
        // Thứ tự tab trùng thứ tự enum: Theo hệ thống, Sáng, Tối
        tabs.selectTab(tabs.getTabAt(ThemeManager.saved(requireContext()).ordinal()));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                ThemeManager.Mode mode = ThemeManager.Mode.values()[tab.getPosition()];
                tabs.postDelayed(() -> {
                    if (isAdded() && mode != ThemeManager.saved(requireContext())) {
                        ThemeManager.apply(requireContext(), mode);
                    }
                }, THEME_SWITCH_DELAY_MS);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
