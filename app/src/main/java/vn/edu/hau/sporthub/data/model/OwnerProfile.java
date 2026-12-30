package vn.edu.hau.sporthub.data.model;

/** Thông tin cụm sân chủ sân gửi khi đăng ký, lưu lồng trong users/{uid}.ownerProfile. */
public class OwnerProfile {
    public String venueName;
    public String address;
    /** SĐT của cụm sân (mặc định điền sẵn bằng SĐT cá nhân). */
    public String phone;

    public OwnerProfile() {
    }

    public OwnerProfile(String venueName, String address, String phone) {
        this.venueName = venueName;
        this.address = address;
        this.phone = phone;
    }
}
