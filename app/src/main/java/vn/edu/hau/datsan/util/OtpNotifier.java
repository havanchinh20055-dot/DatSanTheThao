package vn.edu.hau.datsan.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.repo.UserRepository;

/** Giả lập gửi OTP: hiện mã trong thông báo của điện thoại. */
public final class OtpNotifier {
    private static final String CHANNEL = "otp";
    private static final int NOTIFICATION_ID = 6001;

    private OtpNotifier() {
    }

    /** @return false nếu app không được phép gửi thông báo (khi đó màn hình hiện mã trong hộp thoại). */
    public static boolean show(Context context, String code) {
        NotificationManagerCompat nm = NotificationManagerCompat.from(context);
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        if (!nm.areNotificationsEnabled()) {
            return false;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL,
                context.getString(R.string.otp_channel_name), NotificationManager.IMPORTANCE_HIGH);
        nm.createNotificationChannel(channel);
        NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_key)
                .setContentTitle(context.getString(R.string.otp_notification_title, code))
                .setContentText(context.getString(R.string.otp_notification_text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setTimeoutAfter(UserRepository.RESET_CODE_TTL_MILLIS);
        try {
            nm.notify(NOTIFICATION_ID, b.build());
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

}
