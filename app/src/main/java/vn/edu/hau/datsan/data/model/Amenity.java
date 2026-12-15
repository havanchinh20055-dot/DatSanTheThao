package vn.edu.hau.datsan.data.model;

import java.util.ArrayList;
import java.util.List;

import vn.edu.hau.datsan.R;

/** Tiện ích của sân. Lưu trong CSDL dạng danh sách tên, cách nhau dấu phẩy. */
public enum Amenity {
    PARKING(R.string.amenity_parking, R.drawable.ic_amenity_parking),
    LIGHTS(R.string.amenity_lights, R.drawable.ic_amenity_lights),
    SHOWER(R.string.amenity_shower, R.drawable.ic_amenity_shower),
    DRINKS(R.string.amenity_drinks, R.drawable.ic_amenity_drinks),
    RENTAL(R.string.amenity_rental, R.drawable.ic_amenity_rental),
    WIFI(R.string.amenity_wifi, R.drawable.ic_amenity_wifi);

    public final int labelRes;
    public final int iconRes;

    Amenity(int labelRes, int iconRes) {
        this.labelRes = labelRes;
        this.iconRes = iconRes;
    }

    public static String join(List<Amenity> list) {
        StringBuilder sb = new StringBuilder();
        for (Amenity a : list) {
            if (sb.length() > 0) sb.append(',');
            sb.append(a.name());
        }
        return sb.toString();
    }

    public static List<Amenity> parse(String csv) {
        List<Amenity> list = new ArrayList<>();
        if (csv == null || csv.isEmpty()) return list;
        for (String s : csv.split(",")) {
            try {
                list.add(Amenity.valueOf(s.trim()));
            } catch (IllegalArgumentException ignored) {
                // bỏ qua giá trị lạ
            }
        }
        return list;
    }
}
