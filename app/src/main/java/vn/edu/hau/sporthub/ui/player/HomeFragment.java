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
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;

import java.util.List;
import java.util.Locale;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.databinding.FragmentHomeBinding;
import vn.edu.hau.sporthub.ui.common.ListMotion;
import vn.edu.hau.sporthub.ui.common.SafeNav;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Tab Trang chủ của người chơi. */
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private ListMotion motion;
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
        motion = new ListMotion(binding.list);
        binding.avatar.setOnClickListener(v -> selectBottomTab(R.id.playerAccountFragment));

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

        viewModel.userName().observe(getViewLifecycleOwner(), name -> {
            binding.greeting.setText(name.isEmpty() ? getString(R.string.home_greeting_anonymous)
                    : getString(R.string.home_greeting, name));
            binding.avatar.setText(initial(name));
            binding.avatar.setVisibility(name.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        });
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
                if (chipIds[i] == ids.get(0) && SPORTS[i] != viewModel.sport()) {
                    motion.replayNext(); // đổi môn: các thẻ mới hiện lần lượt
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
            binding.resultCount.setVisibility(View.GONE);
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, state.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        List<Court> list = state.data;
        motion.submit(adapter, list);
        boolean empty = state.status == UiState.Status.SUCCESS && (list == null || list.isEmpty());
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        boolean counted = state.status == UiState.Status.SUCCESS && !empty;
        binding.resultCount.setVisibility(counted ? View.VISIBLE : View.GONE);
        if (counted) {
            binding.resultCount.setText(getResources().getQuantityString(R.plurals.home_court_count,
                    list.size(), list.size()));
        }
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

    /** Chữ cái đầu của tên gọi (từ cuối trong họ tên Việt): "Tạ Trần Đại Dương" → "D". */
    static String initial(String fullName) {
        String n = fullName == null ? "" : fullName.trim();
        if (n.isEmpty()) {
            return "";
        }
        String last = n.substring(n.lastIndexOf(' ') + 1);
        return last.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private void selectBottomTab(int itemId) {
        BottomNavigationView bar = requireActivity().findViewById(R.id.bottomNav);
        if (bar != null) {
            bar.setSelectedItemId(itemId);
        }
    }

    private void clearFilter() {
        viewModel.clearFilter();
        binding.searchInput.setText("");
        checkChip(null);
    }

    private void openDetail(String courtId) {
        Bundle args = new Bundle();
        args.putString(CourtDetailFragment.ARG_COURT_ID, courtId);
        SafeNav.navigate(this, R.id.playerHomeFragment, R.id.toCourtDetail, args); // bỏ qua lần bấm đúp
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
