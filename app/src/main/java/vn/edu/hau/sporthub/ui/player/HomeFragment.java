package vn.edu.hau.sporthub.ui.player;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.chip.Chip;

import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.FragmentHomeBinding;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Tab Trang chủ của người chơi. */
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    /** Chip thứ i ứng với SPORTS[i]; phần tử 0 (null) là "Tất cả". */
    private static final Sport[] SPORTS = {null, Sport.FOOTBALL, Sport.BADMINTON, Sport.PICKLEBALL, Sport.TENNIS};
    private final int[] chipIds = new int[SPORTS.length];

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        CourtAdapter adapter = new CourtAdapter(c -> openDetail(c.id));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);

        buildChips();
        binding.searchInput.setText(viewModel.query());
        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setQuery(s.toString()); // lọc ngay khi gõ
            }
        });
        binding.searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                return true;
            }
            return false;
        });

        viewModel.userName().observe(getViewLifecycleOwner(), name -> binding.greeting.setText(
                name.isEmpty() ? getString(R.string.home_greeting_anonymous) : getString(R.string.home_greeting, name)));
        viewModel.courts().observe(getViewLifecycleOwner(), state -> render(state, adapter));
    }

    private void buildChips() {
        for (int i = 0; i < SPORTS.length; i++) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setCheckable(true);
            chip.setSaveEnabled(false); // trạng thái chọn lấy từ ViewModel
            chip.setText(SPORTS[i] == null ? R.string.sport_all : SPORTS[i].labelRes);
            chipIds[i] = chip.getId();
            binding.sportChips.addView(chip);
        }
        checkChip(viewModel.sport());
        binding.sportChips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) {
                return;
            }
            for (int i = 0; i < SPORTS.length; i++) {
                if (chipIds[i] == ids.get(0)) {
                    viewModel.setSport(SPORTS[i]);
                }
            }
        });
    }

    private void checkChip(@Nullable Sport sport) {
        for (int i = 0; i < SPORTS.length; i++) {
            if (SPORTS[i] == sport) {
                binding.sportChips.check(chipIds[i]);
            }
        }
    }

    private void render(UiState<List<Court>> state, CourtAdapter adapter) {
        binding.loading.setVisibility(state.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        if (state.status == UiState.Status.ERROR) {
            adapter.submitList(null);
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        List<Court> list = state.data;
        adapter.submitList(list);
        boolean empty = state.status == UiState.Status.SUCCESS && (list == null || list.isEmpty());
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (!empty) {
            return;
        }
        if (viewModel.hasAnyCourt()) {
            binding.empty.set(R.drawable.ic_search, R.string.home_no_results_title, R.string.home_no_results_body);
            binding.empty.setAction(R.string.home_clear_filter, v -> clearFilter());
        } else {
            binding.empty.set(R.drawable.ic_place, R.string.home_empty_title, R.string.home_empty_body);
            binding.empty.setAction(0, null);
        }
    }

    private void clearFilter() {
        viewModel.clearFilter();
        binding.searchInput.setText("");
        checkChip(null);
    }

    private void openDetail(String courtId) {
        NavController nav = NavHostFragment.findNavController(this);
        NavDestination current = nav.getCurrentDestination();
        if (current == null || current.getId() != R.id.playerHomeFragment) {
            return; // bấm hai lần liên tiếp: lần thứ hai bỏ qua vì đã rời Trang chủ
        }
        Bundle args = new Bundle();
        args.putString(CourtDetailFragment.ARG_COURT_ID, courtId);
        nav.navigate(R.id.toCourtDetail, args);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(binding.searchInput.getWindowToken(), 0);
        binding.searchInput.clearFocus();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
