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
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.FragmentEditProfileBinding;
import vn.edu.hau.sporthub.ui.auth.AccountForms;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Màn "Sửa thông tin": họ tên, số điện thoại; email chỉ đọc. */
public class EditProfileFragment extends Fragment {
    private FragmentEditProfileBinding binding;
    private EditProfileViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padBottom(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(EditProfileViewModel.class);
        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.saveButton.setOnClickListener(v -> viewModel.save(text(binding.nameLayout), text(binding.phoneLayout)));
        binding.error.setAction(R.string.action_retry, v -> viewModel.load());
        viewModel.user().observe(getViewLifecycleOwner(), this::renderUser);
        viewModel.errors().observe(getViewLifecycleOwner(), this::renderErrors);
        viewModel.save().observe(getViewLifecycleOwner(), this::renderSave);
    }

    private void renderUser(UiState<User> state) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        binding.form.setVisibility(state.status == UiState.Status.SUCCESS ? View.VISIBLE : View.GONE);
        binding.error.setVisibility(state.status == UiState.Status.ERROR ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            binding.error.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
        } else if (state.status == UiState.Status.SUCCESS && state.data != null) {
            binding.emailInput.setText(state.data.email);
            if (viewModel.takePrefill()) {
                binding.nameInput.setText(state.data.fullName);
                binding.phoneInput.setText(state.data.phone);
            }
        }
    }

    private void renderErrors(Map<AccountForms.Field, Integer> e) {
        setError(binding.nameLayout, e.get(AccountForms.Field.NAME));
        setError(binding.phoneLayout, e.get(AccountForms.Field.PHONE));
    }

    private void renderSave(@Nullable UiState<Boolean> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.saveButton, loading);
        if (state == null || loading) {
            return;
        }
        viewModel.saveShown();
        if (state.status == UiState.Status.SUCCESS) {
            AccountMessage.send(this, R.string.profile_saved);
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
