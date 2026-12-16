package vn.edu.hau.datsan.data.model;

import java.util.ArrayList;
import java.util.List;

/** Một sân – đơn vị đặt riêng, có giá riêng. */
public class Court {
    public long id;
    public long ownerId;
    public String name;
    public Sport sport;
    public String courtType;
    public String address;
    public String district;
    public int priceNormal;
    public int pricePeak;
    public List<Amenity> amenities = new ArrayList<>();
    /** Đường dẫn ảnh trong bộ nhớ riêng của app; null thì dùng bìa minh họa. */
    public String imagePath;
    public double rating;
    public int ratingCount;
    public boolean open = true;
    public boolean deleted;
    public String qrToken;

    /** Địa chỉ đầy đủ để hiển thị. */
    /** Sân mới chưa có lượt đánh giá nào thì không hiện điểm 0,0. */
    public boolean hasRatings() {
        return ratingCount > 0;
    }

    public String fullAddress() {
        if (district == null || district.isEmpty()) return address;
        return address + ", " + district;
    }
}
