package vn.edu.hau.sporthub.util;

import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * Mã check-in của một lượt đặt: 6 ký tự, hiện dạng "K7Q-M2P" ở màn chi tiết lượt đặt, để người chơi
 * check-in bằng cách nhập (dán) mã khi không quét được QR tại sân.
 *
 * Mã suy ra cố định từ id lượt đặt (băm SHA-256), nên không phải lưu thêm trường nào vào CSDL và không phải
 * sửa luật bảo mật. Bảng chữ bỏ các ký tự dễ nhầm (0/O, 1/I/L) để đọc và gõ lại không sai. 6 ký tự trên
 * 31 chữ cho gần 900 triệu mã: trùng nhau giữa các lượt của cùng một người là gần như không xảy ra.
 */
public final class CheckInCode {
    public static final int LENGTH = 6;
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    private CheckInCode() {
    }

    /** Mã 6 ký tự viết liền ("K7QM2P"), dùng để so khớp. */
    public static String of(String bookingId) {
        byte[] h = sha256(bookingId);
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt((h[i] & 0xFF) % ALPHABET.length()));
        }
        return sb.toString();
    }

    /** Dạng hiển thị, có gạch giữa cho dễ đọc: "K7Q-M2P". */
    public static String display(String bookingId) {
        String c = of(bookingId);
        return c.substring(0, LENGTH / 2) + "-" + c.substring(LENGTH / 2);
    }

    /**
     * Chuẩn hóa chữ người dùng nhập hoặc dán: bỏ khoảng trắng và gạch, đổi sang chữ hoa.
     * Trả về null nếu không thể là một mã check-in (sai độ dài hoặc có ký tự ngoài bảng chữ).
     */
    @Nullable
    public static String normalize(@Nullable String input) {
        if (input == null) {
            return null;
        }
        String s = input.replaceAll("[\\s\\-–—_.]", "").toUpperCase(Locale.ROOT);
        if (s.length() != LENGTH) {
            return null;
        }
        for (int i = 0; i < s.length(); i++) {
            if (ALPHABET.indexOf(s.charAt(i)) < 0) {
                return null;
            }
        }
        return s;
    }

    private static byte[] sha256(String s) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // SHA-256 luôn có trên Android và JVM
        }
    }
}
