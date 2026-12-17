package vn.edu.hau.sporthub.notify;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.LocaleManagerCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.concurrent.TimeUnit;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.BookingStatus;
import vn.edu.hau.sporthub.ui.auth.SplashActivity;
import vn.edu.hau.sporthub.util.TimeUtils;

/**
 * Chạy lúc giờ bắt đầu − 30 phút (WorkManager gọi doWork trên luồng nền) và hiện thông báo nhắc giờ chơi.
 * Trước khi hiện: kiểm tra quyền thông báo, và đọc lại lượt đặt để bỏ qua nếu lượt đã bị hủy trên máy khác.
 */
public class ReminderWorker extends Worker {
    public static final String CHANNEL_ID = "reminders";
    /** Chờ đọc lượt đặt tối đa chừng này; quá thì vẫn nhắc (thà nhắc thừa còn hơn lỡ giờ). */
    private static final long READ_TIMEOUT_S = 10;

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    /**
     * Android 13+ tự áp ngôn ngữ chọn trong app cho mọi Context. Máy cũ hơn thì AppCompat chỉ áp cho Activity,
     * nên tự tạo Context theo ngôn ngữ đã chọn (nếu biết) để thông báo đúng ngôn ngữ.
     */
    static Context localized(Context ctx) {
        // LocaleManagerCompat đọc ngôn ngữ AppCompat đã lưu (autoStoreLocales), dùng được cả khi app chưa mở
        // Activity nào (WorkManager khởi động tiến trình chỉ để chạy lời nhắc).
        LocaleListCompat chosen = LocaleManagerCompat.getApplicationLocales(ctx);
        if (Build.VERSION.SDK_INT >= 33 || chosen.isEmpty() || chosen.get(0) == null) {
            return ctx;
        }
        Configuration c = new Configuration(ctx.getResources().getConfiguration());
        c.setLocales(new LocaleList(chosen.get(0)));
        return ctx.createConfigurationContext(c);
    }

    /** Tạo kênh thông báo (Android 8+); gọi lại nhiều lần không sao. */
    public static void createChannel(Context context) {
        NotificationManagerCompat.from(context).createNotificationChannel(
                new NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                        .setName(context.getString(R.string.reminder_channel))
                        .setDescription(context.getString(R.string.reminder_channel_desc))
                        .build());
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = localized(getApplicationContext());
        String bookingId = getInputData().getString(Reminders.KEY_BOOKING_ID);
        String owner = getInputData().getString(Reminders.KEY_USER_ID);
        if (bookingId == null || !ReminderPlan.belongsTo(FirebaseAuth.getInstance().getUid(), owner)
                || !canNotify(ctx) || !stillBooked(bookingId)) {
            return Result.success();
        }
        String courtName = getInputData().getString(Reminders.KEY_COURT_NAME);
        String time = ctx.getString(R.string.court_hours_range,
                TimeUtils.formatMinute(getInputData().getInt(Reminders.KEY_START, 0)),
                TimeUtils.formatMinute(getInputData().getInt(Reminders.KEY_END, 0)));
        // Mở lại app như bấm biểu tượng: app đang chạy thì đưa lên trước, giữ nguyên màn đang xem.
        Intent open = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        if (open == null) {
            open = new Intent(ctx, SplashActivity.class);
        }
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        PendingIntent tap = PendingIntent.getActivity(ctx, bookingId.hashCode(), open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        String body = ctx.getString(R.string.reminder_body, courtName == null ? "" : courtName, time);
        createChannel(ctx);
        NotificationCompat.Builder n = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(ctx.getString(R.string.reminder_title))
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(tap)
                .setAutoCancel(true);
        // Người dùng có thể thu hồi quyền ngay lúc này: kiểm tra lại tại chỗ và bắt SecurityException.
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return Result.success();
        }
        try {
            NotificationManagerCompat.from(ctx).notify(bookingId.hashCode(), n.build());
        } catch (SecurityException e) {
            // không có quyền: bỏ qua lần nhắc này
        }
        return Result.success();
    }

    /** Android 13+ cần quyền POST_NOTIFICATIONS; người dùng cũng có thể đã tắt thông báo của app. */
    static boolean canNotify(Context ctx) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(ctx).areNotificationsEnabled();
    }

    /**
     * false khi đọc được mà lượt không còn BOOKED, hoặc luật không cho đọc (lượt không phải của người đang
     * đăng nhập). Lỗi mạng hoặc hết giờ chờ thì coi như vẫn đặt: thà nhắc thừa còn hơn lỡ giờ.
     */
    private static boolean stillBooked(String bookingId) {
        try {
            DocumentSnapshot doc = Tasks.await(FirebaseFirestore.getInstance()
                    .collection("bookings").document(bookingId).get(), READ_TIMEOUT_S, TimeUnit.SECONDS);
            return !doc.exists() || BookingStatus.BOOKED.name().equals(doc.getString("status"));
        } catch (Exception e) {
            for (Throwable t = e; t != null; t = t.getCause()) {
                if (t instanceof FirebaseFirestoreException && ((FirebaseFirestoreException) t).getCode()
                        == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    return false;
                }
            }
            return true;
        }
    }
}
