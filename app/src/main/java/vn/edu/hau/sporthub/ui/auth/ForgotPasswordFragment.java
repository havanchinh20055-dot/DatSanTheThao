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

import vn.edu.hau.sporthub.databinding.FragmentForgotPasswordBinding;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;

public class ForgotPasswordFragment extends Fragment {
    private FragmentForgotPasswordBinding binding;
    private ForgotPasswordViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padAll(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(ForgotPasswordViewModel.class);
        if (savedInstanceState == null) {
            binding.emailInput.setText(requireArguments().getString(RegisterFragment.ARG_EMAIL, ""));
        }

        View.OnClickListener back = v -> NavHostFragment.findNavController(this).navigateUp();
        binding.backButton.setOnClickListener(back);
        binding.backToLoginButton.setOnClickListener(back);
        binding.sendButton.setOnClickListener(v -> submit());
        binding.emailInput.setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });

        viewModel.emailError().observe(getViewLifecycleOwner(), res ->
                binding.emailLayout.setError(res == 0 ? null : getString(res)));
        viewModel.state().observe(getViewLifecycleOwner(), this::render);
    }

    private void submit() {
        viewModel.send(AuthUi.text(binding.emailInput.getText()));
    }

    private void render(@Nullable UiState<Void> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        boolean sent = state != null && state.status == UiState.Status.SUCCESS;
        LoadingButton.setLoading(binding.sendButton, loading);
        binding.emailLayout.setEnabled(!loading);
        binding.formGroup.setVisibility(sent ? View.GONE : View.VISIBLE);
        binding.sentGroup.setVisibility(sent ? View.VISIBLE : View.GONE);
        if (state != null && state.status == UiState.Status.ERROR) {
            AuthUi.snackbar(binding.getRoot(), state.messageRes);
            viewModel.errorShown();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
