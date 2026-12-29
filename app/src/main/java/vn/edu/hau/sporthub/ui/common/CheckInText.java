package vn.edu.hau.sporthub.ui.common;

import android.content.Context;

import java.time.LocalDate;
import java.time.LocalDateTime;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.util.DateText;
import vn.edu.hau.sporthub.util.TimeUtils;

/** Giờ hệ thống mở check-in, viết để đặt giữa câu: "05:00 hôm nay", "05:00 ngày mai", "05:00, Thứ Năm 31/12". */
public final class CheckInText {
    private CheckInText() {
    }

    public static String opensAt(Context ctx, LocalDateTime opens, LocalDate today) {
        String time = TimeUtils.formatMinute(opens.getHour() * 60 + opens.getMinute());
        LocalDate d = opens.toLocalDate();
        if (d.equals(today)) {
            return ctx.getString(R.string.checkin_at_today, time);
        }
        if (d.equals(today.plusDays(1))) {
            return ctx.getString(R.string.checkin_at_tomorrow, time);
        }
        String[] names = ctx.getResources().getStringArray(R.array.weekdays_long);
        return ctx.getString(R.string.checkin_at_day, time, names[d.getDayOfWeek().getValue() - 1],
                DateText.dayMonth(d));
    }
}
