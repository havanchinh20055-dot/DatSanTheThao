package vn.edu.hau.datsan.data.db;

/** Tên tệp, phiên bản và câu lệnh tạo bảng của CSDL (spec §7.1). */
public final class DbContract {
    public static final String DB_NAME = "datsan.db";
    public static final int DB_VERSION = 1;

    public static final String USERS = "users";
    public static final String COURTS = "courts";
    public static final String BOOKINGS = "bookings";
    public static final String FAVORITES = "favorites";
    public static final String PASSWORD_RESETS = "password_resets";

    static final String[] CREATE = {
            "CREATE TABLE users ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "full_name TEXT NOT NULL,"
                    + "phone TEXT NOT NULL UNIQUE,"
                    + "email TEXT NOT NULL UNIQUE,"
                    + "password_hash TEXT NOT NULL,"
                    + "password_salt TEXT NOT NULL,"
                    + "role TEXT NOT NULL,"
                    + "created_at INTEGER NOT NULL)",
            "CREATE TABLE courts ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "owner_id INTEGER NOT NULL REFERENCES users(id),"
                    + "name TEXT NOT NULL,"
                    + "sport TEXT NOT NULL,"
                    + "court_type TEXT,"
                    + "address TEXT NOT NULL,"
                    + "district TEXT,"
                    + "price_normal INTEGER NOT NULL,"
                    + "price_peak INTEGER NOT NULL,"
                    + "amenities TEXT,"
                    + "image_path TEXT,"
                    + "rating REAL,"
                    + "rating_count INTEGER,"
                    + "is_open INTEGER NOT NULL DEFAULT 1,"
                    + "is_deleted INTEGER NOT NULL DEFAULT 0,"
                    + "qr_token TEXT NOT NULL UNIQUE,"
                    + "created_at INTEGER NOT NULL)",
            "CREATE TABLE bookings ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "court_id INTEGER NOT NULL REFERENCES courts(id),"
                    + "user_id INTEGER NOT NULL REFERENCES users(id),"
                    + "date TEXT NOT NULL,"
                    + "start_hour INTEGER NOT NULL,"
                    + "end_hour INTEGER NOT NULL,"
                    + "total_price INTEGER NOT NULL,"
                    + "status TEXT NOT NULL,"
                    + "cancelled_by TEXT,"
                    + "created_at INTEGER NOT NULL,"
                    + "checked_in_at INTEGER,"
                    + "cancelled_at INTEGER)",
            "CREATE INDEX idx_bookings_court_date ON bookings(court_id, date)",
            "CREATE INDEX idx_bookings_user_date ON bookings(user_id, date)",
            "CREATE TABLE favorites ("
                    + "user_id INTEGER NOT NULL REFERENCES users(id),"
                    + "court_id INTEGER NOT NULL REFERENCES courts(id),"
                    + "created_at INTEGER NOT NULL,"
                    + "PRIMARY KEY(user_id, court_id))",
            "CREATE TABLE password_resets ("
                    + "user_id INTEGER PRIMARY KEY REFERENCES users(id),"
                    + "code_hash TEXT NOT NULL,"
                    + "expires_at INTEGER NOT NULL,"
                    + "attempts INTEGER NOT NULL DEFAULT 0)"
    };

    static final String[] TABLES = {PASSWORD_RESETS, FAVORITES, BOOKINGS, COURTS, USERS};

    private DbContract() {
    }
}
