package vn.edu.hau.datsan;

import android.app.Application;

import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.ThemeManager;

/** Lớp Application: nơi khởi tạo các thành phần dùng chung khi app mở. */
public class DatSanApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.apply(this);
        ServiceLocator.init(this);
    }
}
