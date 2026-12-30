package vn.edu.hau.sporthub.ui.admin;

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

import java.util.List;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.AdminPlan;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.FragmentUserDetailBinding;
import vn.edu.hau.sporthub.databinding.ItemAdminCourtBinding;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.Pill;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Chi tiết người dùng (Admin). Nút theo trạng thái duyệt: Chờ duyệt → Từ chối / Duyệt; Đã duyệt → Thu hồi duyệt;
 * Từ chối → Duyệt lại. Công tắc Hiện/Ẩn từng sân. Cuối màn: Khoá / Mở khoá tài khoản.
 */
public class UserDetailFragment extends Fragment {
    public static final String ARG_UID = "uid";

    private FragmentUserDetailBinding binding;
    private UserDetailViewModel viewModel;
    private AdminActionViewModel actions;
    @Nullable
    private User current;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentUserDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(UserDetailViewModel.class);
        actions = new ViewModelProvider(this).get(AdminActionViewModel.class);
        viewModel.start(requireArguments().getString(ARG_UID, ""));

        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.error.setAction(R.string.action_retry, v -> viewModel.retry());
        binding.approveButton.setOnClickListener(v -> ask(AdminPlan.Action.APPROVE));
        binding.rejectButton.setOnClickListener(v -> ask(AdminPlan.Action.REJECT));
        binding.revokeButton.setOnClickListener(v -> ask(AdminPlan.Action.REVOKE));
        binding.lockButton.setOnClickListener(v -> ask(AdminPlan.Action.LOCK));
        binding.unlockButton.setOnClickListener(v -> ask(AdminPlan.Action.UNLOCK));

        viewModel.user().observe(getViewLifecycleOwner(), this::renderUser);
        viewModel.courts().observe(getViewLifecycleOwner(), c -> renderCourts());
        viewModel.bookingCount().observe(getViewLifecycleOwner(), n ->
                binding.bookings.setText(n == null ? "–" : String.valueOf(n)));

        ConfirmSheet.listen(this, actions::perform);
        ConfirmSheet.listenCourt(this, this::setCourtVisible);
        actions.state().observe(getViewLifecycleOwner(), this::renderAction);
    }

    private void ask(AdminPlan.Action action) {
        if (current != null && !actions.isBusy()) {
            ConfirmSheet.show(this, action, current);
        }
    }

    private void renderUser(UiState<User> s) {
        binding.loading.setVisibility(s.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        binding.error.setVisibility(s.status == UiState.Status.ERROR ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(s.status == UiState.Status.SUCCESS ? View.VISIBLE : View.GONE);
        if (s.status == UiState.Status.ERROR) {
            binding.error.set(R.drawable.ic_error_outline, R.string.list_error_title, s.messageRes);
            return;
        }
        if (s.data == null) {
            return;
        }
        User u = s.data;
        current = u;
        String adminUid = ServiceLocator.auth().currentUid();
        String me = adminUid == null ? "" : adminUid;
        boolean owner = u.roleEnum() == Role.OWNER;

        binding.avatar.setText(AdminUi.initial(u.fullName));
        binding.name.setText(AdminUi.text(u.fullName));
        binding.email.setText(AdminUi.text(u.email));
        Pill.role(binding.rolePill, u);
        Pill.account(binding.accountPill, u);
        binding.phone.setText(AdminUi.text(u.phone));
        binding.joined.setText(AdminUi.dayMonthYear(u.createdAt));
        binding.bookingsRow.setVisibility(u.roleEnum() == Role.PLAYER ? View.VISIBLE : View.GONE);

        binding.ownerSection.setVisibility(owner ? View.VISIBLE : View.GONE);
        if (owner) {
            OwnerStatus os = u.ownerStatusEnum();
            binding.venue.setText(u.venueName());
            Pill.ownerStatus(binding.ownerPill, os);
            binding.venueAddress.setText(AdminUi.venueAddress(u));
            String venuePhone = u.ownerProfile == null ? "" : AdminUi.text(u.ownerProfile.phone);
            binding.venueMeta.setText(getString(R.string.admin_address_line, venuePhone,
                    AdminUi.dayMonth(u.submittedOrCreated())));
            boolean showReason = os == OwnerStatus.REJECTED && u.rejectReason != null;
            binding.reason.setVisibility(showReason ? View.VISIBLE : View.GONE);
            if (showReason) {
                binding.reason.setText(getString(R.string.reject_reason_line, u.rejectReason));
            }
            // Nút theo trạng thái duyệt
            binding.rejectButton.setVisibility(os == OwnerStatus.PENDING ? View.VISIBLE : View.GONE);
            binding.revokeButton.setVisibility(os == OwnerStatus.APPROVED ? View.VISIBLE : View.GONE);
            binding.approveButton.setVisibility(os == OwnerStatus.APPROVED ? View.GONE : View.VISIBLE);
            binding.approveButton.setText(os == OwnerStatus.REJECTED ? R.string.admin_action_reapprove
                    : R.string.admin_action_approve);
        }
        boolean canLock = AdminPlan.allowed(AdminPlan.Action.LOCK, u, me);
        boolean canUnlock = AdminPlan.allowed(AdminPlan.Action.UNLOCK, u, me);
        binding.lockButton.setVisibility(canLock ? View.VISIBLE : View.GONE);
        binding.unlockButton.setVisibility(canUnlock ? View.VISIBLE : View.GONE);
        renderCourts();
    }

    /** Danh sách sân với công tắc; chủ sân bị khoá / chưa duyệt thì công tắc mờ (sân đang ẩn tự động). */
    private void renderCourts() {
        List<Court> list = viewModel.courts().getValue();
        if (current == null || current.roleEnum() != Role.OWNER || list == null) {
            return;
        }
        boolean canToggle = AdminPlan.canToggleCourts(current);
        binding.courtsTitle.setText(getString(R.string.admin_owner_courts, list.size()));
        binding.courtsHint.setVisibility(!canToggle && !list.isEmpty() ? View.VISIBLE : View.GONE);
        binding.courtsEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        binding.courtList.removeAllViews();
        boolean busy = actions.isBusy();
        for (Court c : list) {
            ItemAdminCourtBinding row = ItemAdminCourtBinding.inflate(getLayoutInflater(), binding.courtList, true);
            row.name.setText(AdminUi.text(c.name));
            Pill.court(row.status, c);
            row.visibleSwitch.setChecked(c.active);
            row.visibleSwitch.setEnabled(canToggle && !busy);
            row.visibleSwitch.setContentDescription(getString(R.string.admin_court_switch, AdminUi.text(c.name)));
            row.visibleSwitch.setOnCheckedChangeListener((b, checked) -> {
                if (checked != c.active) {
                    // Chưa đổi gì: trả công tắc về trạng thái thật, hỏi xác nhận rồi mới ghi.
                    // Đặt lại đúng c.active nên listener không chạy lại vòng nữa.
                    b.setChecked(c.active);
                    ConfirmSheet.showCourt(this, c.id, AdminUi.text(c.name), checked);
                }
            });
        }
    }

    /** Admin đã xác nhận trên sheet. Tìm lại sân trong danh sách mới nhất (sân có thể vừa đổi trạng thái). */
    private void setCourtVisible(String courtId, boolean visible) {
        List<Court> list = viewModel.courts().getValue();
        if (list == null || current == null || !AdminPlan.canToggleCourts(current)) {
            return;
        }
        for (Court c : list) {
            if (c.id != null && c.id.equals(courtId)) {
                if (c.active != visible) {
                    actions.setCourtVisible(c, visible);
                }
                return;
            }
        }
    }

    private void renderAction(@Nullable UiState<Integer> s) {
        boolean loading = s != null && s.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.lockButton, loading);
        LoadingButton.setLoading(binding.unlockButton, loading);
        renderCourts();
        if (s == null || loading) {
            return;
        }
        int msg = s.status == UiState.Status.SUCCESS && s.data != null ? s.data : s.messageRes;
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
        actions.consumed();
        if (s.status == UiState.Status.ERROR) {
            renderCourts(); // công tắc về lại đúng trạng thái trên máy chủ
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
