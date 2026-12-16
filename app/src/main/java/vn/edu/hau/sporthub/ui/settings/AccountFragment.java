package vn.edu.hau.sporthub.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import java.util.Locale;

import vn.edu.hau.sporthub.BuildConfig;
import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.FragmentAccountBinding;
import vn.edu.hau.sporthub.ui.common.HomeRouter;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.owner.OwnerActivity;
import vn.edu.hau.sporthub.ui.player.PlayerActivity;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ThemeManager;

/** Tab Tài khoản dùng chung cho người chơi và chủ sân: hồ sơ, chọn giao diện, đăng xuất. */
public class AccountFragment extends Fragment {

    /** Chờ hiệu ứng trượt của tab chạy xong rồi mới đổi giao diện (Activity sẽ được tạo lại). */
    private static final long THEME_SWITCH_DELAY_MS = 220;

    private FragmentAccountBinding binding;
    private AccountViewModel viewModel;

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
        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        binding.profileError.setAction(R.string.action_retry, v -> viewModel.load());
        viewModel.profile().observe(getViewLifecycleOwner(), this::renderProfile);
        binding.signOutButton.setOnClickListener(v -> confirmSignOut());

        // Nút tạo 8 sân mẫu: chỉ bản debug, chỉ chủ sân (Kế hoạch mục 6.2)
        if (BuildConfig.DEBUG && requireActivity() instanceof OwnerActivity) {
            binding.seedCourtsButton.setVisibility(View.VISIBLE);
            binding.seedCourtsButton.setOnClickListener(v -> viewModel.seedCourts());
            viewModel.seedState().observe(getViewLifecycleOwner(), this::renderSeed);
        }
        if (BuildConfig.DEBUG && requireActivity() instanceof PlayerActivity) {
            binding.seedBookingsButton.setVisibility(View.VISIBLE);
            binding.seedBookingsButton.setOnClickListener(v -> viewModel.seedBookings());
            viewModel.seedBookingsState().observe(getViewLifecycleOwner(), this::renderSeedBookings);
        }
    }

    private void renderSeed(@Nullable UiState<Integer> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.seedCourtsButton, loading);
        if (state == null || loading) {
            return;
        }
        String message;
        if (state.status == UiState.Status.ERROR) {
            message = getString(state.messageRes);
        } else if (state.data == null || state.data == 0) {
            message = getString(R.string.seed_courts_none);
        } else {
            message = getResources().getQuantityString(R.plurals.seed_courts_created, state.data, state.data);
        }
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).setAnchorView(R.id.bottomNav).show();
        viewModel.seedShown();
    }

    private void renderSeedBookings(@Nullable UiState<Integer> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.seedBookingsButton, loading);
        if (state == null || loading) {
            return;
        }
        String message;
        if (state.status == UiState.Status.ERROR) {
            message = getString(state.messageRes);
        } else if (state.data == null || state.data == 0) {
            message = getString(R.string.seed_bookings_none);
        } else {
            message = getResources().getQuantityString(R.plurals.seed_bookings_created, state.data, state.data);
        }
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).setAnchorView(R.id.bottomNav).show();
        viewModel.seedBookingsShown();
    }

    private void renderProfile(UiState<User> state) {
        binding.profileLoading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        binding.profileError.setVisibility(state.status == UiState.Status.ERROR ? View.VISIBLE : View.GONE);
        binding.profileContent.setVisibility(state.status == UiState.Status.SUCCESS ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            binding.profileError.set(R.drawable.ic_error_outline, R.string.splash_error_title, state.messageRes);
        } else if (state.status == UiState.Status.SUCCESS && state.data != null) {
            User u = state.data;
            String name = u.fullName == null ? "" : u.fullName.trim();
            // Ảnh đại diện: chữ cái đầu của từ cuối trong họ tên (tên gọi), ví dụ "Hà Văn Chính" → "C"
            String[] words = name.split("\\s+");
            String last = words[words.length - 1];
            binding.avatar.setText(last.isEmpty() ? "?" : last.substring(0, 1).toUpperCase(Locale.ROOT));
            binding.fullName.setText(name);
            binding.email.setText(u.email);
            binding.phone.setText(u.phone);
            binding.roleBadge.setText(u.roleEnum() == Role.OWNER ? R.string.auth_role_owner : R.string.auth_role_player);
        }
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.account_sign_out_confirm)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_sign_out, (d, w) -> {
                    viewModel.signOut();
                    HomeRouter.openAuth(requireActivity());
                })
                .show();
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
