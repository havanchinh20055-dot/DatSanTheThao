package vn.edu.hau.sporthub.ui.auth;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import java.time.ZoneId;
import java.util.Date;
import java.util.Map;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.OwnerStatus;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.ActivityAccountStatusBinding;
import vn.edu.hau.sporthub.ui.common.AccessRoute;
import vn.edu.hau.sporthub.ui.common.HomeRouter;
import vn.edu.hau.sporthub.ui.common.LoadingButton;
import vn.edu.hau.sporthub.ui.common.Pill;
import vn.edu.hau.sporthub.ui.common.SessionGate;
import vn.edu.hau.sporthub.ui.common.SessionViewModel;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.ServiceLocator;

/**
 * Màn "Tài khoản đã bị khoá" / "Hồ sơ đang chờ duyệt" / "Hồ sơ bị từ chối".
 * Nghe realtime hồ sơ của chính mình (SessionGate): Admin duyệt xong thì tự vào giao diện chủ sân,
 * mở khoá thì tự vào lại app, không cần đăng nhập lại.
 */
public class AccountStatusActivity extends AppCompatActivity {
    private ActivityAccountStatusBinding binding;
    private AccountStatusViewModel viewModel;
    @Nullable
    private User current;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAccountStatusBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        SystemBarInsets.padAll(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(AccountStatusViewModel.class);
        // Ở lại màn này chừng nào còn là một trong ba trạng thái; đổi sang trạng thái khác thì SessionGate chuyển màn
        SessionViewModel session = SessionGate.watch(this, AccessRoute::isStatusScreen);
        session.user().observe(this, this::render);

        binding.signOutButton.setOnClickListener(v -> {
            ServiceLocator.auth().signOut();
            HomeRouter.openAuth(this);
        });
        binding.primaryButton.setOnClickListener(v -> {
            if (viewModel.editing) {
                send();
            } else {
                viewModel.editing = true;
                render(current);
                binding.venueNameInput.requestFocus();
            }
        });
        binding.venuePhoneInput.setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_DONE) {
                send();
                return true;
            }
            return false;
        });
        viewModel.fieldErrors().observe(this, this::showFieldErrors);
        viewModel.sendState().observe(this, this::renderSend);
    }

    private void render(@Nullable User u) {
        current = u;
        if (u == null) {
            return; // chưa có hồ sơ từ máy chủ (hoặc vừa chuyển màn)
        }
        AccessRoute.Destination d = AccessRoute.of(u);
        binding.loading.setVisibility(View.GONE);
        binding.iconCircle.setVisibility(View.VISIBLE);
        binding.title.setVisibility(View.VISIBLE);
        binding.body.setVisibility(View.VISIBLE);
        binding.summaryCard.setVisibility(d == AccessRoute.Destination.OWNER_PENDING ? View.VISIBLE : View.GONE);
        boolean rejected = d == AccessRoute.Destination.OWNER_REJECTED;
        binding.reason.setVisibility(rejected && u.rejectReason != null ? View.VISIBLE : View.GONE);
        binding.primaryButton.setVisibility(rejected ? View.VISIBLE : View.GONE);
        binding.resubmitForm.setVisibility(rejected && viewModel.editing ? View.VISIBLE : View.GONE);

        if (d == AccessRoute.Destination.LOCKED) {
            icon(R.drawable.ic_lock, R.color.sh_bad_fg, R.color.sh_bad_bg);
            binding.title.setText(R.string.status_locked_title);
            binding.body.setText(u.roleEnum() == Role.OWNER ? R.string.status_locked_body_owner
                    : R.string.status_locked_body);
        } else if (d == AccessRoute.Destination.OWNER_PENDING) {
            icon(R.drawable.ic_hourglass, R.color.sh_wait_fg, R.color.sh_wait_bg);
            binding.title.setText(R.string.status_pending_title);
            binding.body.setText(R.string.status_pending_body);
            binding.venueName.setText(u.venueName());
            Pill.ownerStatus(binding.statusPill, OwnerStatus.PENDING);
            binding.venueAddress.setText(u.ownerProfile == null ? "" : u.ownerProfile.address);
            binding.submittedAt.setText(getString(R.string.status_submitted_on, dateText(u.submittedOrCreated())));
        } else if (rejected) {
            icon(R.drawable.ic_close, R.color.sh_bad_fg, R.color.sh_bad_bg);
            binding.title.setText(R.string.status_rejected_title);
            binding.body.setText(R.string.status_rejected_body);
            binding.reason.setText(getString(R.string.reject_reason_line, u.rejectReason));
            binding.primaryButton.setText(viewModel.editing ? R.string.status_resubmit_send : R.string.status_resubmit);
            if (viewModel.editing && !viewModel.formFilled && u.ownerProfile != null) {
                viewModel.formFilled = true;
                binding.venueNameInput.setText(u.ownerProfile.venueName);
                binding.venueAddressInput.setText(u.ownerProfile.address);
                binding.venuePhoneInput.setText(u.ownerProfile.phone);
            }
        }
    }

    private void icon(@DrawableRes int icon, @ColorRes int fg, @ColorRes int bg) {
        binding.icon.setImageResource(icon);
        binding.icon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, fg)));
        binding.iconCircle.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, bg)));
    }

    private String dateText(@Nullable Date date) {
        return date == null ? "" : DateText.dayMonthYear(date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
    }

    private void send() {
        String name = current == null || current.fullName == null ? "" : current.fullName;
        viewModel.resubmit(name, AuthUi.text(binding.venueNameInput.getText()),
                AuthUi.text(binding.venueAddressInput.getText()), AuthUi.text(binding.venuePhoneInput.getText()));
    }

    private void showFieldErrors(Map<AccountForms.Field, Integer> errors) {
        AuthUi.showError(binding.venueNameLayout, errors, AccountForms.Field.VENUE_NAME);
        AuthUi.showError(binding.venueAddressLayout, errors, AccountForms.Field.VENUE_ADDRESS);
        AuthUi.showError(binding.venuePhoneLayout, errors, AccountForms.Field.VENUE_PHONE);
    }

    private void renderSend(@Nullable UiState<Void> state) {
        boolean loading = state != null && state.status == UiState.Status.LOADING;
        LoadingButton.setLoading(binding.primaryButton, loading);
        AuthUi.setEnabled(!loading, binding.venueNameLayout, binding.venueAddressLayout, binding.venuePhoneLayout,
                binding.signOutButton);
        if (state == null || loading) {
            return;
        }
        if (state.status == UiState.Status.ERROR) {
            AuthUi.snackbar(binding.getRoot(), state.messageRes);
        } else {
            AuthUi.snackbar(binding.getRoot(), R.string.status_resubmitted);
        }
        viewModel.consumed();
    }
}
