package vn.edu.hau.sporthub.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.FragmentLoginBinding;
import vn.edu.hau.sporthub.ui.common.AccessRoute;
import vn.edu.hau.sporthub.ui.common.HomeRouter;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;

public class LoginFragment extends Fragment {
    private FragmentLoginBinding binding;
    private LoginViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padAll(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        binding.loginButton.setOnClickListener(v -> submit());
        binding.passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        // Mang email đã gõ sang màn kế tiếp cho đỡ phải gõ lại
        binding.registerButton.setOnClickListener(v -> navigate(R.id.toRegister));
        binding.forgotButton.setOnClickListener(v -> navigate(R.id.toForgot));

        viewModel.fieldErrors().observe(getViewLifecycleOwner(), errors -> {
            AuthUi.showError(binding.emailLayout, errors, AccountForms.Field.EMAIL);
            AuthUi.showError(binding.passwordLayout, errors, AccountForms.Field.PASSWORD);
        });
        viewModel.state().observe(getViewLifecycleOwner(), this::render);
    }

    private void submit() {
        viewModel.signIn(AuthUi.text(binding.emailInput.getText()), AuthUi.text(binding.passwordInput.getText()));
    }

    private void navigate(int actionId) {
        Bundle args = new Bundle();
        args.putString(RegisterFragment.ARG_EMAIL, AuthUi.text(binding.emailInput.getText()).trim());
        NavHostFragment.findNavController(this).navigate(actionId, args);
    }

    private void render(@Nullable UiState<User> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.loginButton, loading);
        AuthUi.setEnabled(!loading, binding.emailLayout, binding.passwordLayout,
                binding.forgotButton, binding.registerButton);
        if (state == null || loading) {
            return;
        }
        if (state.status == UiState.Status.ERROR) {
            AuthUi.snackbar(binding.getRoot(), state.messageRes);
            viewModel.consumed();
            return;
        }
        User user = state.data;
        viewModel.consumed();
        // Điều hướng theo vai trò và trạng thái: bị khoá / chờ duyệt / bị từ chối thì vào màn trạng thái
        HomeRouter.open(requireActivity(), AccessRoute.of(user));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
