package vn.edu.hau.datsan.data.model;

/** Một tài khoản (người chơi hoặc chủ sân). */
public class User {
    public long id;
    public String fullName;
    public String phone;
    public String email;
    public Role role;

    public User(long id, String fullName, String phone, String email, Role role) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.role = role;
    }

    /** Tên gọi ngắn: chữ cuối của họ tên ("Hà Văn Chính" → "Chính"). */
    public String shortName() {
        if (fullName == null || fullName.trim().isEmpty()) return "";
        String[] parts = fullName.trim().split("\\s+");
        return parts[parts.length - 1];
    }
}
