package vn.edu.hau.sporthub.ui.admin;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.AdminPlan;
import vn.edu.hau.sporthub.data.model.Role;
import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.databinding.SheetAdminConfirmBinding;

/**
 * Bottom sheet xác nhận Duyệt / Từ chối / Thu hồi / Khoá / Mở khoá, và Ẩn / Hiện một sân: tiêu đề, hậu quả,
 * nút Huỷ và nút xác nhận (màu đỏ với thao tác nguy hiểm). Từ chối và Thu hồi bắt buộc nhập lý do.
 * Bấm xác nhận thì trả kết quả qua Fragment Result API cho fragment đã mở sheet (sống qua lần xoay màn hình).
 */
public class ConfirmSheet extends BottomSheetDialogFragment {
    public static final String REQUEST_KEY = "admin_confirm";
    public static final String REQUEST_COURT = "admin_confirm_court";
    private static final String KEY_COURT_ID = "courtId";
    private static final String KEY_VISIBLE = "visible";
    public static final String KEY_ACTION = "action";
    public static final String KEY_UID = "uid";
    public static final String KEY_REASON = "reason";
    private static final String KEY_NAME = "name";
    private static final String KEY_OWNER = "owner";
    private static final String TAG = "admin_confirm";

    private SheetAdminConfirmBinding binding;

    /** Mở sheet từ fragment host; host nghe kết quả bằng {@link #listen}. */
    public static void show(Fragment host, AdminPlan.Action action, User target) {
        if (host.getChildFragmentManager().findFragmentByTag(TAG) != null) {
            return; // bấm hai lần
        }
        Bundle args = new Bundle();
        args.putString(KEY_ACTION, action.name());
        args.putString(KEY_UID, target.uid);
        args.putString(KEY_NAME, target.fullName == null ? "" : target.fullName);
        args.putBoolean(KEY_OWNER, target.roleEnum() == Role.OWNER);
        ConfirmSheet sheet = new ConfirmSheet();
        sheet.setArguments(args);
        sheet.show(host.getChildFragmentManager(), TAG);
    }

    /** Hỏi trước khi Admin bật / tắt công tắc một sân; host nghe bằng {@link #listenCourt}. */
    public static void showCourt(Fragment host, String courtId, String courtName, boolean visible) {
        if (host.getChildFragmentManager().findFragmentByTag(TAG) != null) {
            return;
        }
        Bundle args = new Bundle();
        args.putString(KEY_COURT_ID, courtId);
        args.putString(KEY_NAME, courtName);
        args.putBoolean(KEY_VISIBLE, visible);
        ConfirmSheet sheet = new ConfirmSheet();
        sheet.setArguments(args);
        sheet.show(host.getChildFragmentManager(), TAG);
    }

    public interface OnCourtConfirm {
        void confirm(String courtId, boolean visible);
    }

    public static void listenCourt(Fragment host, OnCourtConfirm onConfirm) {
        host.getChildFragmentManager().setFragmentResultListener(REQUEST_COURT, host.getViewLifecycleOwner(),
                (key, b) -> onConfirm.confirm(b.getString(KEY_COURT_ID), b.getBoolean(KEY_VISIBLE)));
    }

    public interface OnConfirm {
        void confirm(AdminPlan.Action action, String uid, @Nullable String reason);
    }

    public static void listen(Fragment host, OnConfirm onConfirm) {
        host.getChildFragmentManager().setFragmentResultListener(REQUEST_KEY, host.getViewLifecycleOwner(),
                (key, b) -> onConfirm.confirm(AdminPlan.Action.valueOf(b.getString(KEY_ACTION)),
                        b.getString(KEY_UID), b.getString(KEY_REASON)));
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetAdminConfirmBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = requireArguments();
        binding.cancelButton.setOnClickListener(v -> dismiss());
        if (args.containsKey(KEY_COURT_ID)) {
            bindCourt(args);
            return;
        }
        AdminPlan.Action action = AdminPlan.Action.valueOf(args.getString(KEY_ACTION));
        String name = args.getString(KEY_NAME, "");
        boolean owner = args.getBoolean(KEY_OWNER);
        boolean danger = action == AdminPlan.Action.REJECT || action == AdminPlan.Action.REVOKE
                || action == AdminPlan.Action.LOCK;
        binding.title.setText(title(action));
        binding.message.setText(getString(message(action, owner), name));
        binding.confirmButton.setText(confirmLabel(action));
        if (danger) {
            paintDanger();
        }
        boolean needsReason = AdminPlan.needsReason(action);
        binding.reasonLayout.setVisibility(needsReason ? View.VISIBLE : View.GONE);
        binding.confirmButton.setOnClickListener(v -> {
            String reason = binding.reasonInput.getText() == null ? "" : binding.reasonInput.getText().toString();
            if (needsReason && !AdminPlan.validReason(reason)) {
                binding.reasonLayout.setError(getString(R.string.admin_reason_required));
                return;
            }
            Bundle result = new Bundle();
            result.putString(KEY_ACTION, action.name());
            result.putString(KEY_UID, args.getString(KEY_UID));
            result.putString(KEY_REASON, needsReason ? reason.trim() : null);
            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
            dismiss();
        });
    }

    /** Chế độ sân: tắt công tắc = Admin ẩn (nút đỏ), bật = hiện lại. Không cần lý do. */
    private void bindCourt(Bundle args) {
        boolean visible = args.getBoolean(KEY_VISIBLE);
        binding.title.setText(visible ? R.string.admin_confirm_show_court_title : R.string.admin_confirm_hide_court_title);
        binding.message.setText(getString(visible ? R.string.admin_confirm_show_court_body
                : R.string.admin_confirm_hide_court_body, args.getString(KEY_NAME, "")));
        binding.confirmButton.setText(visible ? R.string.admin_action_show_court : R.string.admin_action_hide_court);
        if (!visible) {
            paintDanger();
        }
        binding.reasonLayout.setVisibility(View.GONE);
        binding.confirmButton.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putString(KEY_COURT_ID, args.getString(KEY_COURT_ID));
            result.putBoolean(KEY_VISIBLE, visible);
            getParentFragmentManager().setFragmentResult(REQUEST_COURT, result);
            dismiss();
        });
    }

    private void paintDanger() {
        binding.confirmButton.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.sh_bad_fg)));
        binding.confirmButton.setTextColor(ContextCompat.getColor(requireContext(), R.color.sh_bg));
    }

    private static int title(AdminPlan.Action a) {
        switch (a) {
            case APPROVE:
                return R.string.admin_confirm_approve_title;
            case REJECT:
                return R.string.admin_confirm_reject_title;
            case REVOKE:
                return R.string.admin_confirm_revoke_title;
            case LOCK:
                return R.string.admin_confirm_lock_title;
            default:
                return R.string.admin_confirm_unlock_title;
        }
    }

    private static int message(AdminPlan.Action a, boolean owner) {
        switch (a) {
            case APPROVE:
                return R.string.admin_confirm_approve_body;
            case REJECT:
                return R.string.admin_confirm_reject_body;
            case REVOKE:
                return R.string.admin_confirm_revoke_body;
            case LOCK:
                return owner ? R.string.admin_confirm_lock_body_owner : R.string.admin_confirm_lock_body;
            default:
                return owner ? R.string.admin_confirm_unlock_body_owner : R.string.admin_confirm_unlock_body;
        }
    }

    private static int confirmLabel(AdminPlan.Action a) {
        switch (a) {
            case APPROVE:
                return R.string.admin_action_approve;
            case REJECT:
                return R.string.admin_action_reject;
            case REVOKE:
                return R.string.admin_action_revoke_short;
            case LOCK:
                return R.string.admin_action_lock_short;
            default:
                return R.string.admin_action_unlock_short;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
