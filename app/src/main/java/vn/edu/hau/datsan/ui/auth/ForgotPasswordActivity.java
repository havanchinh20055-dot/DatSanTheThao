package vn.edu.hau.datsan.ui.auth;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.data.repo.UserRepository;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.Forms;
import vn.edu.hau.datsan.util.OtpNotifier;
import vn.edu.hau.datsan.util.ServiceLocator;

/** Quên mật khẩu, 3 bước trong một màn: tài khoản → mã 6 số → mật khẩu mới. */
public class ForgotPasswordActivity extends AppCompatActivity {
    private static final String STATE_STEP = "step";
    private static final String STATE_USER = "user";

    private int step = 1;
    private User user;
    private boolean resending;

    private TextView stepLabel, stepDesc;
    private LinearProgressIndicator progress;
    private TextInputLayout login, code, newPassword, confirm;

    private final ActivityResultLauncher<String> notifyPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> sendCode());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);
        EdgeInsets.padSystemBars(findViewById(R.id.root), true, true);

        stepLabel = findViewById(R.id.stepLabel);
        stepDesc = findViewById(R.id.stepDesc);
        progress = findViewById(R.id.stepProgress);
        login = findViewById(R.id.loginLayout);
        code = findViewById(R.id.codeLayout);
        newPassword = findViewById(R.id.newPasswordLayout);
        confirm = findViewById(R.id.confirmLayout);
        Forms.clearErrorsOnEdit(login, code, newPassword, confirm);

        String prefill = getIntent().getStringExtra(LoginActivity.EXTRA_LOGIN);
        if (prefill != null) Forms.setText(login, prefill);

        findViewById(R.id.backButton).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        findViewById(R.id.sendButton).setOnClickListener(v -> findAccount());
        findViewById(R.id.verifyButton).setOnClickListener(v -> verify());
        findViewById(R.id.resendButton).setOnClickListener(v -> {
            resending = true;
            requestCode();
        });
        findViewById(R.id.saveButton).setOnClickListener(v -> save());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (step > 1) {
                    showStep(step - 1);
                } else {
                    finish();
                }
            }
        });

        if (savedInstanceState != null) {
            long id = savedInstanceState.getLong(STATE_USER, -1);
            user = id > 0 ? ServiceLocator.users().findById(id) : null;
            step = user == null ? 1 : savedInstanceState.getInt(STATE_STEP, 1);
        }
        showStep(step);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_STEP, step);
        if (user != null) out.putLong(STATE_USER, user.id);
    }

    private void showStep(int s) {
        step = s;
        stepLabel.setText(getString(R.string.forgot_step, s));
        progress.setProgressCompat(s, true);
        findViewById(R.id.step1).setVisibility(s == 1 ? android.view.View.VISIBLE : android.view.View.GONE);
        findViewById(R.id.step2).setVisibility(s == 2 ? android.view.View.VISIBLE : android.view.View.GONE);
        findViewById(R.id.step3).setVisibility(s == 3 ? android.view.View.VISIBLE : android.view.View.GONE);
        if (s == 1) {
            stepDesc.setText(R.string.forgot_step1_desc);
        } else if (s == 2) {
            stepDesc.setText(R.string.forgot_step2_desc);
            code.requestFocus();
        } else {
            stepDesc.setText(getString(R.string.forgot_step3_desc, user.phone));
            newPassword.requestFocus();
        }
    }

    private void findAccount() {
        String key = Forms.text(login).trim();
        if (key.isEmpty()) {
            Forms.error(login, getString(R.string.err_login_empty));
            return;
        }
        user = ServiceLocator.users().findByLogin(key);
        if (user == null) {
            Forms.error(login, getString(R.string.err_account_not_found));
            return;
        }
        resending = false;
        requestCode();
    }

    /** Xin quyền thông báo (Android 13+) nếu chưa có, rồi gửi mã. */
    private void requestCode() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !getSharedPreferences("settings", MODE_PRIVATE).getBoolean("asked_notify", false)) {
            getSharedPreferences("settings", MODE_PRIVATE).edit().putBoolean("asked_notify", true).apply();
            notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            sendCode();
        }
    }

    private void sendCode() {
        String c = ServiceLocator.users().createResetCode(user.id, System.currentTimeMillis());
        Forms.setText(code, "");
        if (!OtpNotifier.show(this, c)) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.otp_dialog_title)
                    .setMessage(getString(R.string.otp_dialog_message, c))
                    .setPositiveButton(R.string.ok, null)
                    .show();
        } else if (resending) {
            Snackbar.make(code, R.string.code_resent, Snackbar.LENGTH_SHORT).show();
        }
        showStep(2);
    }

    private void verify() {
        String c = Forms.text(code).trim();
        if (!c.matches("\\d{6}")) {
            Forms.error(code, getString(R.string.err_code_format));
            return;
        }
        UserRepository.ResetCheck r = ServiceLocator.users().verifyResetCode(user.id, c, System.currentTimeMillis());
        switch (r) {
            case OK:
                showStep(3);
                break;
            case WRONG:
                Forms.error(code, getString(R.string.err_code_wrong));
                break;
            case EXPIRED:
                Forms.error(code, getString(R.string.err_code_expired));
                break;
            default:
                Forms.error(code, getString(R.string.err_code_too_many));
                break;
        }
    }

    private void save() {
        String pw = Forms.text(newPassword);
        String pw2 = Forms.text(confirm);
        if (pw.length() < RegisterActivity.MIN_PASSWORD) {
            Forms.error(newPassword, getString(R.string.err_password_short));
            return;
        }
        if (!pw.equals(pw2)) {
            Forms.error(confirm, getString(R.string.err_password_mismatch));
            return;
        }
        // Kiểm lại mã lần cuối để không đổi được mật khẩu khi mã đã hết hạn giữa chừng.
        String c = Forms.text(code).trim();
        if (ServiceLocator.users().verifyResetCode(user.id, c, System.currentTimeMillis())
                != UserRepository.ResetCheck.OK) {
            showStep(2);
            Forms.error(code, getString(R.string.err_code_expired));
            return;
        }
        ServiceLocator.users().setPassword(user.id, pw);
        setResult(RESULT_OK, new Intent().putExtra(LoginActivity.EXTRA_LOGIN, user.phone));
        finish();
    }
}
