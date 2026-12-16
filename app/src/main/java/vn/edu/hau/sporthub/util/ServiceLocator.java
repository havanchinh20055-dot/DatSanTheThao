package vn.edu.hau.sporthub.util;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import vn.edu.hau.sporthub.data.repository.AuthRepository;
import vn.edu.hau.sporthub.data.repository.BookingRepository;
import vn.edu.hau.sporthub.data.repository.CourtRepository;
import vn.edu.hau.sporthub.data.repository.UserRepository;

/**
 * Nơi duy nhất tạo các repository (thay cho thư viện tiêm phụ thuộc như Hilt, để code dễ đọc).
 * Mỗi repository chỉ tạo một lần, khi được dùng lần đầu. Chỉ gọi từ main thread.
 */
public final class ServiceLocator {
    private static AuthRepository auth;
    private static UserRepository users;
    private static CourtRepository courts;
    private static BookingRepository bookings;

    private ServiceLocator() {
    }

    public static AuthRepository auth() {
        if (auth == null) {
            auth = new AuthRepository(FirebaseAuth.getInstance());
        }
        return auth;
    }

    public static UserRepository users() {
        if (users == null) {
            users = new UserRepository(FirebaseFirestore.getInstance());
        }
        return users;
    }

    public static CourtRepository courts() {
        if (courts == null) {
            courts = new CourtRepository(FirebaseFirestore.getInstance());
        }
        return courts;
    }

    public static BookingRepository bookings() {
        if (bookings == null) {
            bookings = new BookingRepository(FirebaseFirestore.getInstance());
        }
        return bookings;
    }
}
