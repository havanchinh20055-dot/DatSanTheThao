package vn.edu.hau.sporthub.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import java.text.DecimalFormatSymbols;
import java.util.Locale;

import vn.edu.hau.sporthub.BuildConfig;
import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.FragmentAccountBinding;
import vn.edu.hau.sporthub.ui.common.HomeRouter;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.SafeNav;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.ui.owner.OwnerActivity;
import vn.edu.hau.sporthub.ui.player.PlayerActivity;
import vn.edu.hau.sporthub.util.ThemeManager;

/** Tab Tài khoản dùng chung cho người chơi và chủ sân: hồ sơ (người chơi có thêm 3 con số), giao diện, đăng xuất. */
public class AccountFragment extends Fragment {

    /** Chờ hiệu ứng trượt của tab chạy xong rồi mới đổi giao diện (Activity sẽ được tạo lại). */
    private static final long THEME_SWITCH_DELAY_MS = 220;
    /** Thứ tự tab ngôn ngữ: Theo hệ thống (rỗng), Tiếng Việt, English. */
    static final String[] LANGUAGE_TAGS = {"", "vi", "en"};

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
        setUpLanguageTabs();
        binding.editProfileRow.setOnClickListener(v -> openChild(R.id.toEditProfile));
        binding.changePasswordRow.setOnClickListener(v -> openChild(R.id.toChangePassword));
        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        binding.profileError.setAction(R.string.action_retry, v -> viewModel.load());
        viewModel.profile().observe(getViewLifecycleOwner(), this::renderProfile);
        binding.signOutButton.setOnClickListener(v -> confirmSignOut());
        binding.versionText.setText(getString(R.string.app_version, BuildConfig.VERSION_NAME));

        if (requireActivity() instanceof PlayerActivity) {
            viewModel.startPlayerSummary();
            viewModel.summary().observe(getViewLifecycleOwner(), this::renderSummary);
        }

        // Nút tạo dữ liệu mẫu (Kế hoạch mục 6.2): chỉ có ở bản debug và ẩn sẵn, để màn hình khi demo giống
        // bản phát hành. Nhấn giữ dòng phiên bản ở cuối trang mới hiện nút (chủ sân: sân mẫu, người chơi: lượt đặt mẫu).
        if (BuildConfig.DEBUG && requireActivity() instanceof OwnerActivity) {
            binding.seedCourtsButton.setOnClickListener(v -> viewModel.seedCourts());
            viewModel.seedState().observe(getViewLifecycleOwner(), this::renderSeed);
            revealOnLongPress(binding.seedCourtsButton);
        }
        if (BuildConfig.DEBUG && requireActivity() instanceof PlayerActivity) {
            binding.seedBookingsButton.setOnClickListener(v -> viewModel.seedBookings());
            viewModel.seedBookingsState().observe(getViewLifecycleOwner(), this::renderSeedBookings);
            revealOnLongPress(binding.seedBookingsButton);
        }
    }

    private void revealOnLongPress(View button) {
        binding.versionText.setOnLongClickListener(v -> {
            button.setVisibility(button.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            return true;
        });
    }

    /** Ba con số của người chơi; lỗi tải thì ẩn cả dải, không làm phiền thẻ hồ sơ. */
    private void renderSummary(@Nullable PlayerSummary s) {
        binding.summary.setVisibility(s == null ? View.GONE : View.VISIBLE);
        if (s == null) {
            return;
        }
        binding.summaryUpcoming.setText(String.valueOf(s.upcoming));
        binding.summaryCheckedIn.setText(String.valueOf(s.checkedIn));
        char sep = DecimalFormatSymbols.getInstance(getResources().getConfiguration().getLocales().get(0))
                .getDecimalSeparator();
        binding.summaryHours.setText(s.hoursText(sep));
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
            Role role = u.roleEnum();
            binding.roleBadge.setText(role == Role.ADMIN ? R.string.role_admin
                    : role == Role.OWNER ? R.string.auth_role_owner : R.string.auth_role_player);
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

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshSummary(); // lượt "sắp tới" có thể đã thành "đã qua" khi quay lại tab
        int message = AccountMessage.take(this);
        if (message != 0) {
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).setAnchorView(R.id.bottomNav).show();
            viewModel.refresh(); // thông tin vừa sửa
        }
    }

    /** Màn Tài khoản có ở cả hai nav graph (người chơi, chủ sân) với id khác nhau, nên lấy id đích hiện tại. */
    private void openChild(int actionId) {
        NavDestination cur = NavHostFragment.findNavController(this).getCurrentDestination();
        if (cur != null) {
            SafeNav.navigate(this, cur.getId(), actionId, null);
        }
    }

    /**
     * Đổi ngôn ngữ trong app (spec mục 7): AppCompat lưu lựa chọn (Android 13+ do hệ thống lưu, máy cũ nhờ
     * autoStoreLocales trong manifest) và tạo lại Activity với chuỗi của ngôn ngữ mới.
     */
    private void setUpLanguageTabs() {
        TabLayout tabs = binding.languageTabs;
        tabs.selectTab(tabs.getTabAt(languageIndex(AppCompatDelegate.getApplicationLocales())));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int i = tab.getPosition();
                tabs.postDelayed(() -> {
                    if (isAdded() && i != languageIndex(AppCompatDelegate.getApplicationLocales())) {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(LANGUAGE_TAGS[i]));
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

    /** Vị trí tab theo ngôn ngữ đang đặt: rỗng = theo hệ thống. */
    static int languageIndex(LocaleListCompat locales) {
        if (locales.isEmpty() || locales.get(0) == null) {
            return 0;
        }
        String lang = locales.get(0).getLanguage();
        for (int i = 1; i < LANGUAGE_TAGS.length; i++) {
            if (LANGUAGE_TAGS[i].equals(lang)) {
                return i;
            }
        }
        return 0;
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
