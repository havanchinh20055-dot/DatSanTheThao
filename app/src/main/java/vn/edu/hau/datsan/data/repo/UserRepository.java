package vn.edu.hau.datsan.data.repo;

import vn.edu.hau.datsan.data.model.Role;
import vn.edu.hau.datsan.data.model.User;

/** Tài khoản, đăng nhập và đặt lại mật khẩu. */
public interface UserRepository {
    enum RegisterResult { OK, PHONE_TAKEN, EMAIL_TAKEN }

    enum ResetCheck { OK, WRONG, EXPIRED, TOO_MANY }

    /** Thời gian hiệu lực của mã đặt lại mật khẩu. */
    long RESET_CODE_TTL_MILLIS = 5 * 60 * 1000L;
    int RESET_MAX_ATTEMPTS = 5;

    RegisterResult register(String fullName, String phone, String email, String password, Role role);

    /** @return null nếu sai tài khoản hoặc mật khẩu. */
    User login(String phoneOrEmail, String password);

    User findByLogin(String phoneOrEmail);

    User findById(long id);

    RegisterResult updateProfile(long id, String fullName, String phone);

    boolean changePassword(long id, String oldPw, String newPw);

    /** Tạo mã 6 số (lưu dạng băm), hiệu lực 5 phút; trả về mã để hiển thị. */
    String createResetCode(long userId, long nowMillis);

    ResetCheck verifyResetCode(long userId, String code, long nowMillis);

    /** Đặt mật khẩu mới và xoá mã đặt lại. */
    void setPassword(long userId, String newPw);
}
