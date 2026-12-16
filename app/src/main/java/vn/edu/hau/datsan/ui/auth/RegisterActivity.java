package vn.edu.hau.datsan.ui.auth;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputLayout;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.User;
import vn.edu.hau.datsan.data.repo.UserRepository;
import vn.edu.hau.datsan.ui.common.AccountForms;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.Forms;
import vn.edu.hau.datsan.ui.common.Navigator;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;
import vn.edu.hau.datsan.util.TextNormalizer;

public class RegisterActivity extends AppCompatActivity {
    public static final int MIN_PASSWORD = AccountForms.PASSWORD_MIN;

    private static final String STATE_ROLE_TAB = "role_tab";
    private TabLayout roleTabs;
    private TextInputLayout name, phone, email, password, confirm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        EdgeInsets.padSystemBars(findViewById(R.id.root), true, true);

        roleTabs = findViewById(R.id.roleTabs);
        if (Role.OWNER.name().equals(getIntent().getStringExtra(LoginActivity.EXTRA_ROLE))) {
            roleTabs.selectTab(roleTabs.getTabAt(1));
        }
        if (savedInstanceState != null) {
            TabLayout.Tab t = roleTabs.getTabAt(savedInstanceState.getInt(STATE_ROLE_TAB, 0));
            if (t != null) t.select();
        }
        name = findViewById(R.id.nameLayout);
        phone = findViewById(R.id.phoneLayout);
        email = findViewById(R.id.emailLayout);
        password = findViewById(R.id.passwordLayout);
        confirm = findViewById(R.id.confirmLayout);
        Forms.clearErrorsOnEdit(name, phone, email, password, confirm);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.loginButton).setOnClickListener(v -> finish());
        findViewById(R.id.registerButton).setOnClickListener(v -> submit());
    }

    private void submit() {
        String fullName = Forms.text(name).trim();
        String p = TextNormalizer.normalizePhone(Forms.text(phone));
        String e = TextNormalizer.normalizeEmail(Forms.text(email));
        String pw = Forms.text(password);
        String pw2 = Forms.text(confirm);
        // Kiểm từ dưới lên để con trỏ dừng ở ô sai đầu tiên.
        boolean ok = true;
        if (!pw.equals(pw2)) {
            Forms.error(confirm, getString(R.string.err_password_mismatch));
            ok = false;
        }
        if (pw.length() < MIN_PASSWORD) {
            Forms.error(password, getString(R.string.err_password_short));
            ok = false;
        }
        if (!TextNormalizer.isValidEmail(e)) {
            Forms.error(email, getString(R.string.err_email_invalid));
            ok = false;
        }
        if (!TextNormalizer.isValidPhone(p)) {
            Forms.error(phone, getString(R.string.err_phone_invalid));
            ok = false;
        }
        if (fullName.isEmpty()) {
            Forms.error(name, getString(R.string.err_name_empty));
            ok = false;
        }
        if (!ok) return;

        Role role = roleTabs.getSelectedTabPosition() == 1 ? Role.OWNER : Role.PLAYER;
        UserRepository users = ServiceLocator.users();
        switch (users.register(fullName, p, e, pw, role)) {
            case PHONE_TAKEN:
                Forms.error(phone, getString(R.string.err_phone_taken));
                return;
            case EMAIL_TAKEN:
                Forms.error(email, getString(R.string.err_email_taken));
                return;
            default:
                User u = users.login(p, pw);
                new SessionManager(this).login(u);
                Navigator.openHome(this, u.role);
        }
    }

    /** TabLayout không tự lưu tab đang chọn: giữ vai trò khi xoay màn / đổi giao diện. */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_ROLE_TAB, roleTabs.getSelectedTabPosition());
    }
}
