package vn.edu.hau.sporthub.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.FragmentAdminUsersBinding;
import vn.edu.hau.sporthub.ui.common.SimpleTextWatcher;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Tab Người dùng: tìm theo tên/email, lọc theo vai trò hoặc bị khoá; bấm một dòng để mở Chi tiết. */
public class UsersFragment extends Fragment {
    private FragmentAdminUsersBinding binding;
    private AdminViewModel viewModel;
    private UserAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminUsersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);
        adapter = new UserAdapter(u -> AdminActivity.openUser(this, u.uid));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);

        if (savedInstanceState == null) {
            binding.searchInput.setText(viewModel.userQuery());
        }
        binding.filterChips.check(chipFor(viewModel.userKind()));
        binding.searchInput.addTextChangedListener(new SimpleTextWatcher(() -> {
            CharSequence text = binding.searchInput.getText();
            viewModel.setUserFilter(text == null ? "" : text.toString(), viewModel.userKind());
            render();
        }));
        binding.filterChips.setOnCheckedStateChangeListener((group, ids) -> {
            if (!ids.isEmpty()) {
                viewModel.setUserFilter(viewModel.userQuery(), kindFor(ids.get(0)));
                render();
            }
        });
        viewModel.users().observe(getViewLifecycleOwner(), s -> render());
    }

    private static int chipFor(UserFilter.Kind k) {
        switch (k) {
            case PLAYER:
                return R.id.chipPlayers;
            case OWNER:
                return R.id.chipOwners;
            case LOCKED:
                return R.id.chipLocked;
            default:
                return R.id.chipAll;
        }
    }

    private static UserFilter.Kind kindFor(int chipId) {
        if (chipId == R.id.chipPlayers) {
            return UserFilter.Kind.PLAYER;
        }
        if (chipId == R.id.chipOwners) {
            return UserFilter.Kind.OWNER;
        }
        return chipId == R.id.chipLocked ? UserFilter.Kind.LOCKED : UserFilter.Kind.ALL;
    }

    private void render() {
        UiState<List<User>> s = viewModel.users().getValue();
        if (s == null || binding == null) {
            return;
        }
        binding.loading.setVisibility(s.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        if (s.status == UiState.Status.ERROR) {
            adapter.submitList(null);
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, s.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        List<User> list = UserFilter.apply(viewModel.currentUsers(), viewModel.userQuery(), viewModel.userKind());
        adapter.submitList(list);
        boolean empty = s.status == UiState.Status.SUCCESS && list.isEmpty();
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            binding.empty.set(R.drawable.ic_search, R.string.admin_users_empty_title, R.string.admin_users_empty_body);
            binding.empty.setAction(0, null);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
