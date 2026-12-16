package vn.edu.hau.sporthub.ui.player;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.model.Sport;
import vn.edu.hau.sporthub.util.TextNormalizer;

/** Tìm theo tên (không phân biệt dấu, hoa/thường) và lọc theo môn. Lớp thuần Java, có unit test. */
public final class CourtFilter {
    private CourtFilter() {
    }

    /** Trả danh sách mới, sắp theo tên; không sửa danh sách đầu vào. sport = null là tất cả các môn. */
    public static List<Court> apply(List<Court> courts, @Nullable String query, @Nullable Sport sport) {
        String q = TextNormalizer.normalize(query);
        List<Court> out = new ArrayList<>();
        for (Court c : courts) {
            if (sport != null && c.sportEnum() != sport) {
                continue;
            }
            if (!q.isEmpty() && !TextNormalizer.normalize(c.name).contains(q)) {
                continue;
            }
            out.add(c);
        }
        Collections.sort(out, Comparator.comparing(c -> TextNormalizer.normalize(c.name)));
        return out;
    }
}
