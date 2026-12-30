package vn.edu.hau.sporthub.ui.admin;

import androidx.annotation.Nullable;

import java.time.ZoneId;
import java.util.Date;
import java.util.Locale;

import vn.edu.hau.sporthub.data.model.User;
import vn.edu.hau.sporthub.util.DateText;

/** Vài hàm hiển thị dùng chung ở các màn Admin. */
final class AdminUi {
    private AdminUi() {
    }

    /** Chữ cái đầu của tên gọi (từ cuối trong họ tên), giống ảnh đại diện ở tab Tài khoản. */
    static String initial(@Nullable String fullName) {
        String name = fullName == null ? "" : fullName.trim();
        if (name.isEmpty()) {
            return "?";
        }
        String[] words = name.split("\\s+");
        return words[words.length - 1].substring(0, 1).toUpperCase(Locale.ROOT);
    }

    static String dayMonth(@Nullable Date d) {
        return d == null ? "" : DateText.dayMonth(d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
    }

    static String dayMonthYear(@Nullable Date d) {
        return d == null ? "" : DateText.dayMonthYear(d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
    }

    static String text(@Nullable String s) {
        return s == null ? "" : s;
    }

    static String venueAddress(User u) {
        return u.ownerProfile == null ? "" : text(u.ownerProfile.address);
    }
}
