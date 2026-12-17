package vn.edu.hau.sporthub;

import android.app.Application;
import android.util.Log;

import com.google.firebase.FirebaseApp;

import vn.edu.hau.sporthub.notify.ReminderWorker;
import vn.edu.hau.sporthub.notify.Reminders;
import vn.edu.hau.sporthub.util.ThemeManager;

/** Lớp Application của SportHub: chạy một lần khi tiến trình app khởi động. */
public class SportHubApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Áp chế độ sáng/tối đã lưu trước khi Activity đầu tiên được vẽ, để không bị nháy màu
        ThemeManager.applySaved(this);
        // Nhắc giờ chơi: kênh thông báo và WorkManager dùng chung cho cả app
        ReminderWorker.createChannel(this);
        Reminders.init(this);
        if (BuildConfig.DEBUG) {
            // Kiểm tra nhanh khi phát triển: Firebase đã khởi tạo với đúng project trong google-services.json
            Log.d("SportHub", "Firebase project: " + FirebaseApp.getInstance().getOptions().getProjectId());
        }
    }
}
