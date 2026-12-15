package vn.edu.hau.datsan.data.repo;

import java.util.List;

import vn.edu.hau.datsan.data.model.Court;

/** Sân yêu thích của người chơi. */
public interface FavoriteRepository {
    /** Thêm hoặc bỏ yêu thích; trả về trạng thái mới. */
    boolean toggle(long userId, long courtId);

    boolean isFavorite(long userId, long courtId);

    /** Sân yêu thích, gồm cả sân tạm đóng, bỏ sân đã xoá; mới thêm trước. */
    List<Court> list(long userId);
}
