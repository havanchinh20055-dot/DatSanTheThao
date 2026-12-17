package vn.edu.hau.sporthub.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.databinding.FragmentChangePasswordBinding;
import vn.edu.hau.sporthub.ui.auth.AccountForms;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Màn "Đổi mật khẩu": mật khẩu hiện tại, mật khẩu mới, nhập lại. */
public class ChangePasswordFragment extends Fragment {
    private FragmentChangePasswordBinding binding;
    private ChangePasswordViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentChangePasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padBottom(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(ChangePasswordViewModel.class);
        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.saveButton.setOnClickListener(v -> viewModel.save(text(binding.currentLayout),
                text(binding.newLayout), text(binding.confirmLayout)));
        viewModel.errors().observe(getViewLifecycleOwner(), this::renderErrors);
        viewModel.result().observe(getViewLifecycleOwner(), this::renderResult);
    }

    private void renderErrors(Map<AccountForms.Field, Integer> e) {
        setError(binding.currentLayout, e.get(AccountForms.Field.CURRENT));
        setError(binding.newLayout, e.get(AccountForms.Field.PASSWORD));
        setError(binding.confirmLayout, e.get(AccountForms.Field.CONFIRM));
    }

    private void renderResult(@Nullable UiState<Boolean> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.saveButton, loading);
        if (state == null || loading) {
            return;
        }
        viewModel.resultShown();
        if (state.status == UiState.Status.SUCCESS) {
            AccountMessage.send(this, R.string.password_changed);
            NavHostFragment.findNavController(this).navigateUp();
        } else {
            Snackbar.make(binding.getRoot(), state.messageRes, Snackbar.LENGTH_LONG).show();
        }
    }

    private void setError(TextInputLayout layout, @Nullable Integer res) {
        layout.setError(res == null ? null : getString(res));
    }

    private static String text(TextInputLayout layout) {
        return layout.getEditText() == null || layout.getEditText().getText() == null
                ? "" : layout.getEditText().getText().toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
