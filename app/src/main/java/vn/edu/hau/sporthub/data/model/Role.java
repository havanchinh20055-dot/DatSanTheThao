package vn.edu.hau.sporthub.data.model;

import androidx.annotation.Nullable;

/** Vai trò của tài khoản. Trên Firestore lưu bằng key chữ thường ("player" / "owner"). */
public enum Role {
    PLAYER("player"),
    OWNER("owner");

    private final String key;

    Role(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    /** Key lạ hoặc null thì trả null, để nơi gọi tự xử lý hồ sơ hỏng. */
    @Nullable
    public static Role fromKey(@Nullable String key) {
        for (Role r : values()) {
            if (r.key.equals(key)) {
                return r;
            }
        }
        return null;
    }
}
