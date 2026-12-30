package vn.edu.hau.sporthub.ui.admin;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.ActivityLog;
import vn.edu.hau.sporthub.data.model.ActivityType;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Câu hiển thị của một dòng "Hoạt động gần đây": mẫu câu theo loại (strings.xml) + phần tên đã lưu. */
public final class ActivityText {
    private ActivityText() {
    }

    public static String line(Context ctx, ActivityLog a) {
        String who = a.message == null ? "" : a.message;
        ActivityType t = a.typeEnum();
        return t == null ? who : ctx.getString(template(t), who);
    }

    @StringRes
    static int template(ActivityType t) {
        switch (t) {
            case PLAYER_REGISTERED:
                return R.string.activity_player_registered;
            case OWNER_SUBMITTED:
                return R.string.activity_owner_submitted;
            case OWNER_RESUBMITTED:
                return R.string.activity_owner_resubmitted;
            case OWNER_APPROVED:
                return R.string.activity_owner_approved;
            case OWNER_REJECTED:
                return R.string.activity_owner_rejected;
            case OWNER_REVOKED:
                return R.string.activity_owner_revoked;
            case USER_LOCKED:
                return R.string.activity_user_locked;
            case USER_UNLOCKED:
                return R.string.activity_user_unlocked;
            case COURT_HIDDEN:
                return R.string.activity_court_hidden;
            case COURT_SHOWN:
                return R.string.activity_court_shown;
            case COURT_CREATED:
                return R.string.activity_court_created;
            default:
                return R.string.activity_booking_created;
        }
    }

    /** "Vừa xong", "5 phút trước", "08:12" (hôm nay), "Hôm qua, 21:30", "28/12". */
    public static String when(Context ctx, @Nullable Date date, LocalDateTime now) {
        if (date == null) {
            return ctx.getString(R.string.activity_just_now); // vừa ghi, máy chủ chưa trả giờ
        }
        LocalDateTime t = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        long minutes = Duration.between(t, now).toMinutes();
        if (minutes < 1) {
            return ctx.getString(R.string.activity_just_now);
        }
        if (minutes < 60) {
            return ctx.getString(R.string.activity_minutes_ago, (int) minutes);
        }
        String hm = TimeUtils.formatMinute(t.getHour() * 60 + t.getMinute());
        if (t.toLocalDate().equals(now.toLocalDate())) {
            return hm;
        }
        if (t.toLocalDate().equals(now.toLocalDate().minusDays(1))) {
            return ctx.getString(R.string.activity_yesterday_at, hm);
        }
        return DateText.dayMonth(t.toLocalDate());
    }
}
