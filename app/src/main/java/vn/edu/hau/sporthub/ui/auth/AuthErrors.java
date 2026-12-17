package vn.edu.hau.sporthub.ui.auth;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.firestore.FirebaseFirestoreException;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.repository.BookingNotCancellableException;
import vn.edu.hau.sporthub.data.repository.CourtUnavailableException;
import vn.edu.hau.sporthub.data.repository.NetworkTimeoutException;
import vn.edu.hau.sporthub.data.repository.SlotTakenException;

/** Đổi lỗi của Firebase sang câu thông báo người dùng hiểu được (id chuỗi, có bản vi và en). */
public final class AuthErrors {
    private AuthErrors() {
    }

    @StringRes
    public static int messageFor(@Nullable Exception e) {
        // Lỗi ném ra trong transaction có thể bị Firestore bọc lại: tìm trong cả chuỗi nguyên nhân.
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SlotTakenException) {
                return R.string.err_slot_taken;
            }
            if (t instanceof CourtUnavailableException) {
                return R.string.err_court_unavailable;
            }
            if (t instanceof BookingNotCancellableException) {
                return R.string.err_cannot_cancel;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        if (e instanceof FirebaseNetworkException || e instanceof NetworkTimeoutException) {
            return R.string.err_no_network;
        }
        if (e instanceof FirebaseFirestoreException) {
            return messageForFirestoreCode(((FirebaseFirestoreException) e).getCode());
        }
        if (e instanceof FirebaseAuthException) {
            return messageForCode(((FirebaseAuthException) e).getErrorCode());
        }
        return R.string.err_generic;
    }

    /** Như messageFor, nhưng sai mật khẩu khi xác thực lại (đổi mật khẩu) thì báo "Mật khẩu hiện tại không đúng". */
    @StringRes
    public static int messageForReauth(@Nullable Exception e) {
        if (e instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) e).getErrorCode();
            if ("ERROR_INVALID_CREDENTIAL".equals(code) || "ERROR_WRONG_PASSWORD".equals(code)) {
                return R.string.err_current_password_wrong;
            }
        }
        return messageFor(e);
    }

    /** Firestore báo UNAVAILABLE khi không kết nối được máy chủ (thường là mất mạng). */
    @StringRes
    public static int messageForFirestoreCode(@Nullable FirebaseFirestoreException.Code code) {
        return code == FirebaseFirestoreException.Code.UNAVAILABLE ? R.string.err_no_network : R.string.err_generic;
    }

    /** Mã lỗi của FirebaseAuthException, ví dụ "ERROR_WRONG_PASSWORD". */
    @StringRes
    public static int messageForCode(@Nullable String code) {
        if (code == null) {
            return R.string.err_generic;
        }
        switch (code) {
            case "ERROR_INVALID_EMAIL":
                return R.string.err_email_invalid;
            case "ERROR_INVALID_CREDENTIAL":
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_USER_NOT_FOUND":
                return R.string.err_wrong_credentials;
            case "ERROR_EMAIL_ALREADY_IN_USE":
                return R.string.err_email_in_use;
            case "ERROR_WEAK_PASSWORD":
                return R.string.err_password_short;
            case "ERROR_TOO_MANY_REQUESTS":
                return R.string.err_too_many_requests;
            case "ERROR_USER_DISABLED":
                return R.string.err_user_disabled;
            default:
                return R.string.err_generic;
        }
    }
}
