package vn.edu.hau.sporthub.ui.owner;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.Map;
import java.util.function.IntConsumer;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.FragmentCourtEditBinding;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Thêm sân (courtId rỗng) hoặc sửa/xóa sân. */
public class CourtEditFragment extends Fragment {
    /** Trùng tên argument trong owner_nav_graph.xml. */
    static final String ARG_COURT_ID = "courtId";
    private static final String TAG_OPEN = "openPicker";
    private static final String TAG_CLOSE = "closePicker";

    private FragmentCourtEditBinding binding;
    private CourtEditViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCourtEditBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padBottom(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(CourtEditViewModel.class);
        viewModel.start(requireArguments().getString(ARG_COURT_ID, ""));

        boolean editing = viewModel.isEditing();
        binding.title.setText(editing ? R.string.court_edit_title : R.string.court_add_title);
        binding.deleteButton.setVisibility(editing ? View.VISIBLE : View.GONE);
        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());

        binding.sportGroup.setOnCheckedStateChangeListener((group, ids) -> {
            binding.cover.setSport(selectedSport());
            if (!ids.isEmpty()) {
                binding.sportError.setVisibility(View.GONE);
            }
        });
        binding.imageInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                binding.cover.setImageUrl(text(binding.imageInput.getText()));
            }
        });
        binding.priceInput.addTextChangedListener(new GroupDigitsWatcher());
        binding.openButton.setOnClickListener(v -> pickTime(TAG_OPEN, viewModel.hours().getValue()[0]));
        binding.closeButton.setOnClickListener(v -> pickTime(TAG_CLOSE, viewModel.hours().getValue()[1]));
        reattachPickers();
        binding.saveButton.setOnClickListener(v -> save());
        binding.deleteButton.setOnClickListener(v -> confirmDelete());

        viewModel.hours().observe(getViewLifecycleOwner(), h -> {
            binding.openButton.setText(getString(R.string.court_open_at) + "  " + TimeUtils.formatMinute(h[0]));
            binding.closeButton.setText(getString(R.string.court_close_at) + "  " + TimeUtils.formatMinute(h[1]));
        });
        viewModel.original().observe(getViewLifecycleOwner(), this::renderOriginal);
        viewModel.fieldErrors().observe(getViewLifecycleOwner(), this::showErrors);
        viewModel.saveState().observe(getViewLifecycleOwner(), this::renderSave);
    }

    private void renderOriginal(UiState<Court> state) {
        boolean loading = state.status == UiState.Status.LOADING;
        binding.loading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.saveButton.setEnabled(!loading);
        if (state.status == UiState.Status.ERROR) {
            Snackbar.make(binding.getRoot(), state.messageRes, Snackbar.LENGTH_LONG).show();
            return;
        }
        if (state.status != UiState.Status.SUCCESS || viewModel.formFilled) {
            return;
        }
        Court c = state.data;
        if (c == null) { // sân đã bị xóa ở nơi khác
            Snackbar.make(binding.getRoot(), R.string.court_gone_title, Snackbar.LENGTH_LONG).show();
            NavHostFragment.findNavController(this).navigateUp();
            return;
        }
        viewModel.formFilled = true;
        binding.nameInput.setText(c.name);
        binding.addressInput.setText(c.address);
        binding.priceInput.setText(String.valueOf(c.pricePerHour));
        binding.imageInput.setText(c.imageUrl);
        Sport s = c.sportEnum();
        if (s != null) {
            binding.sportGroup.check(chipId(s));
        }
        binding.cover.setSport(s);
        binding.cover.setImageUrl(c.imageUrl);
    }

    private void save() {
        binding.cover.setImageUrl(text(binding.imageInput.getText()));
        viewModel.save(text(binding.nameInput.getText()), selectedSport(), text(binding.addressInput.getText()),
                text(binding.priceInput.getText()), text(binding.imageInput.getText()));
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.court_delete)
                .setMessage(R.string.court_delete_confirm)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.delete())
                .show();
    }

    private void showErrors(Map<CourtForm.Field, Integer> errors) {
        setError(binding.nameLayout, errors.get(CourtForm.Field.NAME));
        setError(binding.addressLayout, errors.get(CourtForm.Field.ADDRESS));
        setError(binding.priceLayout, errors.get(CourtForm.Field.PRICE));
        setError(binding.imageLayout, errors.get(CourtForm.Field.IMAGE_URL));
        binding.sportError.setVisibility(errors.containsKey(CourtForm.Field.SPORT) ? View.VISIBLE : View.GONE);
        binding.hoursError.setVisibility(errors.containsKey(CourtForm.Field.HOURS) ? View.VISIBLE : View.GONE);
    }

    private void renderSave(@Nullable UiState<Integer> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.saveButton, loading);
        binding.deleteButton.setEnabled(!loading);
        if (state == null || loading) {
            return;
        }
        viewModel.consumed();
        if (state.status == UiState.Status.ERROR) {
            Snackbar.make(binding.getRoot(), state.messageRes, Snackbar.LENGTH_LONG).show();
            return;
        }
        // Báo trên màn danh sách (màn này đóng ngay), neo trên thanh tab
        View host = requireActivity().findViewById(android.R.id.content);
        int message = state.data;
        NavHostFragment.findNavController(this).navigateUp();
        Snackbar.make(host, message, Snackbar.LENGTH_SHORT).setAnchorView(R.id.bottomNav).show();
    }

    private void pickTime(String tag, int minute) {
        int m = Math.min(minute, 1439);
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(m / 60)
                .setMinute(m % 60)
                .setTitleText(tag.equals(TAG_OPEN) ? R.string.court_open_at : R.string.court_close_at)
                .build();
        listen(picker, tag);
        picker.show(getChildFragmentManager(), tag);
    }

    /** Sau khi xoay, hộp chọn giờ được hệ thống tạo lại nhưng mất listener: gắn lại. */
    private void reattachPickers() {
        for (String tag : new String[]{TAG_OPEN, TAG_CLOSE}) {
            Fragment f = getChildFragmentManager().findFragmentByTag(tag);
            if (f instanceof MaterialTimePicker) {
                listen((MaterialTimePicker) f, tag);
            }
        }
    }

    private void listen(MaterialTimePicker picker, String tag) {
        IntConsumer set = tag.equals(TAG_OPEN) ? viewModel::setOpen : viewModel::setClose;
        picker.addOnPositiveButtonClickListener(v ->
                set.accept(TimeUtils.roundToHalfHour(picker.getHour() * 60 + picker.getMinute())));
    }

    @Nullable
    private Sport selectedSport() {
        int id = binding.sportGroup.getCheckedChipId();
        if (id == R.id.sportFootball) {
            return Sport.FOOTBALL;
        } else if (id == R.id.sportBadminton) {
            return Sport.BADMINTON;
        } else if (id == R.id.sportPickleball) {
            return Sport.PICKLEBALL;
        } else if (id == R.id.sportTennis) {
            return Sport.TENNIS;
        }
        return null;
    }

    private static int chipId(Sport s) {
        switch (s) {
            case FOOTBALL:
                return R.id.sportFootball;
            case BADMINTON:
                return R.id.sportBadminton;
            case PICKLEBALL:
                return R.id.sportPickleball;
            default:
                return R.id.sportTennis;
        }
    }

    private void setError(TextInputLayout layout, @Nullable Integer res) {
        layout.setError(res == null ? null : getString(res));
    }

    private static String text(@Nullable CharSequence s) {
        return s == null ? "" : s.toString();
    }

    /** Tự chèn dấu chấm khi gõ giá: 250000 → 250.000. */
    private class GroupDigitsWatcher implements TextWatcher {
        private boolean editing;

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            if (editing) {
                return;
            }
            String grouped = CourtForm.groupDigits(s.toString());
            if (!grouped.equals(s.toString())) {
                editing = true;
                s.replace(0, s.length(), grouped);
                editing = false;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
