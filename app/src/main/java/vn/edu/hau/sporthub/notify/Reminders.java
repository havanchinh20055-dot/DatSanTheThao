package vn.edu.hau.sporthub.notify;

import android.content.Context;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import vn.edu.hau.sporthub.data.model.Booking;

/**
 * Hẹn và hủy thông báo nhắc giờ chơi (spec mục 7). Mỗi lượt có một việc WorkManager tên "reminder_{bookingId}":
 * hẹn lại thì thay việc cũ (REPLACE), hủy lượt thì hủy việc theo tên. WorkManager giữ lịch qua khởi động lại máy.
 *
 * Giữ WorkManager (không giữ Context) trong biến tĩnh, khởi tạo một lần ở SportHubApp, để ViewModel gọi được
 * mà không cần Context.
 */
public final class Reminders {
    static final String TAG = "reminder";
    static final String KEY_BOOKING_ID = "bookingId";
    static final String KEY_COURT_NAME = "courtName";
    static final String KEY_USER_ID = "userId";
    static final String KEY_START = "startMinute";
    static final String KEY_END = "endMinute";

    private static WorkManager work;
    /** Đã đồng bộ trong tiến trình này chưa (kể cả khi Activity được khôi phục sau khi hệ thống tắt app). */
    private static boolean synced;

    private Reminders() {
    }

    public static void init(Context context) {
        work = WorkManager.getInstance(context.getApplicationContext());
    }

    static String name(String bookingId) {
        return "reminder_" + bookingId;
    }

    /** Hẹn nhắc cho một lượt; giờ nhắc đã qua (còn dưới 30 phút) thì không hẹn. */
    public static void schedule(Booking b) {
        if (work == null || b.id == null) {
            return;
        }
        long delayMs = Duration.between(LocalDateTime.now(), ReminderPlan.remindAt(b)).toMillis();
        if (delayMs <= 0) {
            return;
        }
        Data data = new Data.Builder()
                .putString(KEY_BOOKING_ID, b.id)
                .putString(KEY_COURT_NAME, b.courtName)
                .putString(KEY_USER_ID, b.userId)
                .putInt(KEY_START, b.startMinute)
                .putInt(KEY_END, b.endMinute)
                .build();
        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .addTag(TAG)
                .build();
        work.enqueueUniqueWork(name(b.id), ExistingWorkPolicy.REPLACE, req);
    }

    public static void cancel(String bookingId) {
        if (work != null && bookingId != null) {
            work.cancelUniqueWork(name(bookingId));
        }
    }

    /** Chưa đồng bộ thành công trong tiến trình này (hoặc vừa đăng xuất): lần đồng bộ trước lỗi thì vẫn true. */
    public static boolean needsSync() {
        return !synced;
    }

    /** Mở app: hẹn lại lượt sắp tới, hủy nhắc của lượt đã hủy / đã check-in / đã qua giờ nhắc. */
    public static void sync(List<Booking> mine) {
        synced = true; // chỉ đánh dấu khi đã có danh sách lượt đặt (đọc thành công)
        ReminderPlan plan = ReminderPlan.plan(mine, LocalDateTime.now());
        for (Booking b : plan.schedule) {
            schedule(b);
        }
        for (String id : plan.cancel) {
            cancel(id);
        }
    }

    /** Đăng xuất: người dùng sau trên cùng máy không nhận nhắc của người trước. */
    public static void cancelAll() {
        synced = false; // người đăng nhập sau cần đồng bộ lịch của chính họ
        if (work != null) {
            work.cancelAllWorkByTag(TAG);
        }
    }
}
