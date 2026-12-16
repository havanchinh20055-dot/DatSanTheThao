package vn.edu.hau.sporthub;

import android.app.Application;

import vn.edu.hau.sporthub.util.ThemeManager;

/** Lớp Application của SportHub: chạy một lần khi tiến trình app khởi động. */
public class SportHubApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Áp chế độ sáng/tối đã lưu trước khi Activity đầu tiên được vẽ, để không bị nháy màu
        ThemeManager.applySaved(this);
    }
}
