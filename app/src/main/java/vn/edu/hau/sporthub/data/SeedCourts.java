package vn.edu.hau.sporthub.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.util.TextNormalizer;

/**
 * 8 sân mẫu cho tài khoản chủ sân demo (Kế hoạch mục 6.2). Để trống ảnh: app dùng bìa minh họa.
 * Giờ mở cửa tròn giờ, trong khung 06:00 – 22:00 của hệ thống.
 */
public final class SeedCourts {
    private SeedCourts() {
    }

    public static List<Court> all(String ownerId) {
        return Arrays.asList(
                court(ownerId, "Sân bóng Mỹ Đình", Sport.FOOTBALL, "8 Lê Đức Thọ, Nam Từ Liêm, Hà Nội", 500_000, 360, 1320),
                court(ownerId, "Sân bóng Thành Công", Sport.FOOTBALL, "57 Huỳnh Thúc Kháng, Đống Đa, Hà Nội", 450_000, 420, 1320),
                court(ownerId, "Cầu lông Thanh Xuân", Sport.BADMINTON, "203 Nguyễn Trãi, Thanh Xuân, Hà Nội", 120_000, 360, 1320),
                court(ownerId, "Cầu lông Cầu Giấy", Sport.BADMINTON, "15 Trần Thái Tông, Cầu Giấy, Hà Nội", 100_000, 360, 1260),
                court(ownerId, "Pickleball Long Biên", Sport.PICKLEBALL, "2 Nguyễn Văn Cừ, Long Biên, Hà Nội", 200_000, 360, 1320),
                court(ownerId, "Pickleball Tây Hồ", Sport.PICKLEBALL, "36 Xuân Diệu, Tây Hồ, Hà Nội", 250_000, 420, 1320),
                court(ownerId, "Tennis Ciputra", Sport.TENNIS, "Khu đô thị Ciputra, Bắc Từ Liêm, Hà Nội", 350_000, 360, 1260),
                court(ownerId, "Tennis Hoàn Kiếm", Sport.TENNIS, "1 Trần Hưng Đạo, Hoàn Kiếm, Hà Nội", 300_000, 360, 1320));
    }

    /** Bỏ các sân đã có tên trùng (so sánh không dấu, không hoa/thường), để bấm lại không tạo trùng. */
    public static List<Court> missing(List<Court> all, Collection<String> existingNames) {
        Set<String> have = new HashSet<>();
        for (String n : existingNames) {
            have.add(TextNormalizer.normalize(n));
        }
        List<Court> out = new ArrayList<>();
        for (Court c : all) {
            if (!have.contains(TextNormalizer.normalize(c.name))) {
                out.add(c);
            }
        }
        return out;
    }

    private static Court court(String ownerId, String name, Sport sport, String address, long price,
                               int open, int close) {
        Court c = new Court();
        c.ownerId = ownerId;
        c.name = name;
        c.sport = sport.key();
        c.address = address;
        c.pricePerHour = price;
        c.openMinute = open;
        c.closeMinute = close;
        c.imageUrl = "";
        c.active = true;
        return c;
    }
}
