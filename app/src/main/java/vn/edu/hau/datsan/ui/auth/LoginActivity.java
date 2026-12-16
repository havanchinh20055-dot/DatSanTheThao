package vn.edu.hau.datsan.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputLayout;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.data.repo.UserRepository;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.Forms;
import vn.edu.hau.datsan.ui.common.Navigator;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

public class LoginActivity extends AppCompatActivity {
    static final String EXTRA_ROLE = "role";
    static final String EXTRA_LOGIN = "login";

    private static final String STATE_ROLE_TAB = "role_tab";
    private TabLayout roleTabs;
    private TextInputLayout loginLayout;
    private TextInputLayout passwordLayout;

    private final ActivityResultLauncher<Intent> forgotLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Forms.setText(loginLayout, result.getData().getStringExtra(EXTRA_LOGIN));
                    Forms.setText(passwordLayout, "");
                    passwordLayout.requestFocus();
                    Snackbar.make(loginLayout, R.string.password_reset_done, Snackbar.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        EdgeInsets.padSystemBars(findViewById(R.id.root), true, true);

        roleTabs = findViewById(R.id.roleTabs);
        if (savedInstanceState != null) {
            TabLayout.Tab t = roleTabs.getTabAt(savedInstanceState.getInt(STATE_ROLE_TAB, 0));
            if (t != null) t.select();
        }
        loginLayout = findViewById(R.id.loginLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        Forms.clearErrorsOnEdit(loginLayout, passwordLayout);
        roleTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                loginLayout.setError(null);
                loginLayout.setErrorEnabled(false);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        findViewById(R.id.loginButton).setOnClickListener(v -> attemptLogin());
        passwordLayout.getEditText().setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
        findViewById(R.id.registerButton).setOnClickListener(v -> startActivity(
                new Intent(this, RegisterActivity.class).putExtra(EXTRA_ROLE, selectedRole().name())));
        findViewById(R.id.forgotButton).setOnClickListener(v -> forgotLauncher.launch(
                new Intent(this, ForgotPasswordActivity.class).putExtra(EXTRA_LOGIN, Forms.text(loginLayout).trim())));
    }

    private Role selectedRole() {
        return roleTabs.getSelectedTabPosition() == 1 ? Role.OWNER : Role.PLAYER;
    }

    private void attemptLogin() {
        String login = Forms.text(loginLayout).trim();
        String password = Forms.text(passwordLayout);
        if (login.isEmpty()) {
            Forms.error(loginLayout, getString(R.string.err_login_empty));
            return;
        }
        if (password.isEmpty()) {
            Forms.error(passwordLayout, getString(R.string.err_password_empty));
            return;
        }
        UserRepository users = ServiceLocator.users();
        if (users.findByLogin(login) == null) {
            Forms.error(loginLayout, getString(R.string.err_account_not_found));
            return;
        }
        User user = users.login(login, password);
        if (user == null) {
            Forms.error(passwordLayout, getString(R.string.err_wrong_password));
            return;
        }
        if (user.role != selectedRole()) {
            String roleName = getString(user.role == Role.OWNER ? R.string.role_owner : R.string.role_player);
            Forms.error(loginLayout, getString(R.string.err_wrong_role, roleName));
            return;
        }
        new SessionManager(this).login(user);
        Navigator.openHome(this, user.role);
    }

    /** TabLayout không tự lưu tab đang chọn: giữ vai trò khi xoay màn / đổi giao diện. */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_ROLE_TAB, roleTabs.getSelectedTabPosition());
    }
}
