package vn.edu.hau.sporthub.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.databinding.FragmentRegisterBinding;
import vn.edu.hau.sporthub.ui.common.AccessRoute;
import vn.edu.hau.sporthub.ui.common.HomeRouter;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Đăng ký tài khoản mới, hoặc (completeProfile = true) bổ sung hồ sơ cho tài khoản đăng ký dở. */
public class RegisterFragment extends Fragment {
    /** Trùng tên argument trong auth_nav_graph.xml. */
    static final String ARG_COMPLETE_PROFILE = "completeProfile";
    static final String ARG_EMAIL = "email";

    private FragmentRegisterBinding binding;
    private RegisterViewModel viewModel;
    private boolean completeProfile;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padAll(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(RegisterViewModel.class);
        Bundle args = requireArguments();
        completeProfile = args.getBoolean(ARG_COMPLETE_PROFILE, false);

        if (completeProfile) {
            binding.title.setText(R.string.auth_complete_title);
            binding.completeBody.setVisibility(View.VISIBLE);
            binding.emailGroup.setVisibility(View.GONE);
            binding.passwordGroup.setVisibility(View.GONE);
            binding.haveAccountRow.setVisibility(View.GONE);
            binding.submitButton.setText(R.string.auth_complete_button);
            binding.phoneInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
            // Thoát khỏi "Hoàn tất hồ sơ" = đăng xuất, để không kẹt ở tài khoản thiếu hồ sơ
            requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                    new OnBackPressedCallback(true) {
                        @Override
                        public void handleOnBackPressed() {
                            ServiceLocator.auth().signOut();
                            HomeRouter.openAuth(requireActivity());
                        }
                    });
        } else if (savedInstanceState == null) {
            binding.emailInput.setText(args.getString(ARG_EMAIL, ""));
        }

        binding.backButton.setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        binding.loginButton.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.submitButton.setOnClickListener(v -> submit());
        // Ô cuối của phần chung: chủ sân thì nhảy xuống ô Tên cụm sân, người chơi thì gửi luôn
        (completeProfile ? binding.phoneInput : binding.confirmInput).setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_DONE) {
                if (selectedRole() == Role.OWNER) {
                    binding.venueNameInput.requestFocus();
                } else {
                    submit();
                }
                return true;
            }
            return false;
        });
        binding.venuePhoneInput.setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        binding.roleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                binding.roleError.setVisibility(View.GONE);
            }
            updateOwnerSection();
        });
        updateOwnerSection(); // sau khi xoay màn hình, nút vai trò đã chọn được khôi phục mà không gọi listener

        viewModel.fieldErrors().observe(getViewLifecycleOwner(), this::showFieldErrors);
        viewModel.state().observe(getViewLifecycleOwner(), this::render);
    }

    @Nullable
    private Role selectedRole() {
        int id = binding.roleGroup.getCheckedButtonId();
        if (id == R.id.rolePlayer) {
            return Role.PLAYER;
        }
        return id == R.id.roleOwner ? Role.OWNER : null;
    }

    /**
     * Chọn Chủ sân: hiện mục "Thông tin cụm sân" và đổi nút thành "Gửi hồ sơ" (hồ sơ chờ Quản trị viên duyệt).
     * SĐT cụm sân để trống thì điền sẵn bằng SĐT cá nhân.
     */
    private void updateOwnerSection() {
        boolean owner = selectedRole() == Role.OWNER;
        binding.ownerGroup.setVisibility(owner ? View.VISIBLE : View.GONE);
        if (owner) {
            binding.submitButton.setText(R.string.register_send_profile);
            if (AuthUi.text(binding.venuePhoneInput.getText()).isEmpty()) {
                binding.venuePhoneInput.setText(AuthUi.text(binding.phoneInput.getText()).trim());
            }
        } else {
            binding.submitButton.setText(completeProfile ? R.string.auth_complete_button : R.string.auth_register_button);
        }
    }

    private void submit() {
        String name = AuthUi.text(binding.nameInput.getText());
        String phone = AuthUi.text(binding.phoneInput.getText());
        RegisterViewModel.Venue venue = new RegisterViewModel.Venue(AuthUi.text(binding.venueNameInput.getText()),
                AuthUi.text(binding.venueAddressInput.getText()), AuthUi.text(binding.venuePhoneInput.getText()));
        if (completeProfile) {
            viewModel.completeProfile(name, phone, selectedRole(), venue);
        } else {
            viewModel.register(name, AuthUi.text(binding.emailInput.getText()), phone,
                    AuthUi.text(binding.passwordInput.getText()),
                    AuthUi.text(binding.confirmInput.getText()), selectedRole(), venue);
        }
    }

    private void showFieldErrors(Map<AccountForms.Field, Integer> errors) {
        AuthUi.showError(binding.nameLayout, errors, AccountForms.Field.NAME);
        AuthUi.showError(binding.emailLayout, errors, AccountForms.Field.EMAIL);
        AuthUi.showError(binding.phoneLayout, errors, AccountForms.Field.PHONE);
        AuthUi.showError(binding.passwordLayout, errors, AccountForms.Field.PASSWORD);
        AuthUi.showError(binding.confirmLayout, errors, AccountForms.Field.CONFIRM);
        AuthUi.showError(binding.venueNameLayout, errors, AccountForms.Field.VENUE_NAME);
        AuthUi.showError(binding.venueAddressLayout, errors, AccountForms.Field.VENUE_ADDRESS);
        AuthUi.showError(binding.venuePhoneLayout, errors, AccountForms.Field.VENUE_PHONE);
        // Lỗi vai trò dùng key null (vai trò không phải ô nhập)
        binding.roleError.setVisibility(errors.containsKey(null) ? View.VISIBLE : View.GONE);
    }

    private void render(@Nullable UiState<AccessRoute.Destination> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.submitButton, loading);
        AuthUi.setEnabled(!loading, binding.rolePlayer, binding.roleOwner, binding.nameLayout,
                binding.emailLayout, binding.phoneLayout, binding.passwordLayout, binding.confirmLayout,
                binding.venueNameLayout, binding.venueAddressLayout, binding.venuePhoneLayout,
                binding.backButton, binding.loginButton);
        if (state == null || loading) {
            return;
        }
        if (state.status == UiState.Status.ERROR) {
            AuthUi.snackbar(binding.getRoot(), state.messageRes);
            viewModel.consumed();
            return;
        }
        AccessRoute.Destination destination = state.data;
        viewModel.consumed();
        HomeRouter.open(requireActivity(), destination);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
