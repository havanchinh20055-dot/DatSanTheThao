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

import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.AdminPlan;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.FragmentAdminApprovalsBinding;
import vn.edu.hau.sporthub.ui.common.UiState;

/** Tab Duyệt chủ sân: lọc theo trạng thái duyệt; Duyệt / Từ chối ngay trên thẻ (qua bottom sheet xác nhận). */
public class ApprovalsFragment extends Fragment {
    private FragmentAdminApprovalsBinding binding;
    private AdminViewModel viewModel;
    private AdminActionViewModel actions;
    private ApprovalAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminApprovalsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);
        actions = new ViewModelProvider(this).get(AdminActionViewModel.class);
        adapter = new ApprovalAdapter(u -> AdminActivity.openUser(this, u.uid),
                u -> ConfirmSheet.show(this, AdminPlan.Action.APPROVE, u),
                u -> ConfirmSheet.show(this, AdminPlan.Action.REJECT, u));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());

        binding.filterChips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) {
                return;
            }
            int id = ids.get(0);
            viewModel.setApprovalFilter(id == R.id.chipApproved ? OwnerStatus.APPROVED
                    : id == R.id.chipRejected ? OwnerStatus.REJECTED : OwnerStatus.PENDING);
        });
        viewModel.approvalFilter().observe(getViewLifecycleOwner(), s -> {
            binding.filterChips.check(s == OwnerStatus.APPROVED ? R.id.chipApproved
                    : s == OwnerStatus.REJECTED ? R.id.chipRejected : R.id.chipPending);
            render();
        });
        viewModel.users().observe(getViewLifecycleOwner(), s -> render());

        ConfirmSheet.listen(this, actions::perform);
        actions.state().observe(getViewLifecycleOwner(), this::renderAction);
    }

    private void render() {
        UiState<List<User>> s = viewModel.users().getValue();
        if (s == null) {
            return;
        }
        binding.loading.setVisibility(s.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        List<User> all = viewModel.currentUsers();
        binding.chipPending.setText(getString(R.string.admin_filter_pending_count, UserFilter.pendingCount(all)));
        if (s.status == UiState.Status.ERROR) {
            adapter.submitList(null);
            binding.empty.setVisibility(View.VISIBLE);
            binding.empty.set(R.drawable.ic_error_outline, R.string.list_error_title, s.messageRes);
            binding.empty.setAction(R.string.action_retry, v -> viewModel.retry());
            return;
        }
        OwnerStatus filter = viewModel.approvalFilter().getValue();
        List<User> list = UserFilter.owners(all, filter == null ? OwnerStatus.PENDING : filter);
        adapter.submitList(list);
        boolean empty = s.status == UiState.Status.SUCCESS && list.isEmpty();
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            binding.empty.set(R.drawable.ic_verified, R.string.admin_approvals_empty_title,
                    filter == OwnerStatus.PENDING ? R.string.admin_approvals_empty_pending : 0);
            binding.empty.setAction(0, null);
        }
    }

    private void renderAction(@Nullable UiState<Integer> s) {
        if (s == null || s.status == UiState.Status.LOADING) {
            return;
        }
        int msg = s.status == UiState.Status.SUCCESS && s.data != null ? s.data : s.messageRes;
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).setAnchorView(R.id.bottomNav).show();
        actions.consumed();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
