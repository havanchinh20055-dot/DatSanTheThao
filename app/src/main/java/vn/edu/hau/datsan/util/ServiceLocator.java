package vn.edu.hau.datsan.util;

import android.content.Context;

import vn.edu.hau.datsan.data.db.AppDatabase;
import vn.edu.hau.datsan.data.repo.BookingRepository;
import vn.edu.hau.datsan.data.repo.CourtRepository;
import vn.edu.hau.datsan.data.repo.FavoriteRepository;
import vn.edu.hau.datsan.data.repo.StatsRepository;
import vn.edu.hau.datsan.data.repo.UserRepository;
import vn.edu.hau.datsan.data.repo.sqlite.SqliteBookingRepository;
import vn.edu.hau.datsan.data.repo.sqlite.SqliteCourtRepository;
import vn.edu.hau.datsan.data.repo.sqlite.SqliteFavoriteRepository;
import vn.edu.hau.datsan.data.repo.sqlite.SqliteStatsRepository;
import vn.edu.hau.datsan.data.repo.sqlite.SqliteUserRepository;

/**
 * Nơi duy nhất tạo repository. Khi có bản online, chỉ cần thay các lớp Sqlite* ở đây
 * bằng lớp gọi API mà không phải sửa màn hình nào.
 */
public final class ServiceLocator {
    private static UserRepository users;
    private static CourtRepository courts;
    private static BookingRepository bookings;
    private static FavoriteRepository favorites;
    private static StatsRepository stats;

    private ServiceLocator() {
    }

    public static synchronized void init(Context context) {
        if (users != null) return;
        AppDatabase db = AppDatabase.get(context);
        users = new SqliteUserRepository(db);
        courts = new SqliteCourtRepository(db);
        bookings = new SqliteBookingRepository(db, courts, users);
        favorites = new SqliteFavoriteRepository(db);
        stats = new SqliteStatsRepository(db, bookings);
    }

    /** Mở CSDL (lần đầu sẽ tạo dữ liệu mẫu). Gọi trên luồng nền lúc khởi động. */
    public static void warmUp(Context context) {
        AppDatabase.get(context).getWritableDatabase();
    }

    public static UserRepository users() {
        return users;
    }

    public static CourtRepository courts() {
        return courts;
    }

    public static BookingRepository bookings() {
        return bookings;
    }

    public static FavoriteRepository favorites() {
        return favorites;
    }

    public static StatsRepository stats() {
        return stats;
    }
}
