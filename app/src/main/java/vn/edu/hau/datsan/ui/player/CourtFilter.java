package vn.edu.hau.datsan.ui.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.model.Sport;
import vn.edu.hau.datsan.util.TextNormalizer;

/**
 * Tìm, lọc và sắp xếp danh sách sân ở Trang chủ. Lớp thuần Java (không phụ thuộc Android)
 * để kiểm thử bằng JUnit.
 */
public class CourtFilter {
    public enum Sort { DEFAULT, PRICE_ASC, PRICE_DESC, RATING }

    /** Từ khoá tìm theo tên, địa chỉ, quận (không phân biệt dấu, hoa/thường). */
    public String query = "";
    /** null = tất cả các môn. */
    public Sport sport;
    /** Khoảng giá giờ thường, tính cả hai đầu; null = không giới hạn. */
    public Integer minPrice;
    public Integer maxPrice;
    public boolean freeTodayOnly;
    public Sort sort = Sort.DEFAULT;

    /**
     * @param freeSlots số khung còn trống hôm nay theo id sân; sân không có trong map coi như 0.
     * @return danh sách mới, không sửa danh sách đầu vào.
     */
    public List<Court> apply(List<Court> courts, Map<Long, Integer> freeSlots) {
        String q = TextNormalizer.normalize(query);
        List<Court> out = new ArrayList<>();
        for (Court c : courts) {
            if (sport != null && c.sport != sport) continue;
            if (minPrice != null && c.priceNormal < minPrice) continue;
            if (maxPrice != null && c.priceNormal > maxPrice) continue;
            if (freeTodayOnly && free(freeSlots, c.id) <= 0) continue;
            if (!q.isEmpty() && !haystack(c).contains(q)) continue;
            out.add(c);
        }
        Comparator<Court> cmp = comparator();
        if (cmp != null) Collections.sort(out, cmp);
        return out;
    }

    /** Số điều kiện đang bật trong bảng lọc (giá, còn trống, sắp xếp). */
    public int sheetFilterCount() {
        int n = 0;
        if (minPrice != null || maxPrice != null) n++;
        if (freeTodayOnly) n++;
        if (sort != Sort.DEFAULT) n++;
        return n;
    }

    public boolean hasSheetFilters() {
        return sheetFilterCount() > 0;
    }

    /** Bỏ các điều kiện của bảng lọc, giữ từ khoá và môn. */
    public void clearSheetFilters() {
        minPrice = null;
        maxPrice = null;
        freeTodayOnly = false;
        sort = Sort.DEFAULT;
    }

    private static int free(Map<Long, Integer> freeSlots, long id) {
        Integer n = freeSlots.get(id);
        return n == null ? 0 : n;
    }

    private static String haystack(Court c) {
        return TextNormalizer.normalize(c.name + " " + c.address + " " + c.district);
    }

    private Comparator<Court> comparator() {
        switch (sort) {
            case PRICE_ASC:
                return (a, b) -> Integer.compare(a.priceNormal, b.priceNormal);
            case PRICE_DESC:
                return (a, b) -> Integer.compare(b.priceNormal, a.priceNormal);
            case RATING:
                return (a, b) -> Double.compare(b.rating, a.rating);
            default:
                return null;
        }
    }
}
