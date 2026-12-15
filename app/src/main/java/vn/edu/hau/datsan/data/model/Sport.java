package vn.edu.hau.datsan.data.model;

import vn.edu.hau.datsan.R;

/** Các môn thể thao, kèm chữ hiển thị, biểu tượng và màu bìa minh họa. */
public enum Sport {
    FOOTBALL(R.string.sport_football, R.drawable.ic_sport_football,
            R.color.cover_football_start, R.color.cover_football_end,
            new String[]{"Sân 5 người", "Sân 7 người", "Sân 11 người"}),
    BADMINTON(R.string.sport_badminton, R.drawable.ic_sport_badminton,
            R.color.cover_badminton_start, R.color.cover_badminton_end,
            new String[]{"Sân đơn", "Sân đôi"}),
    TENNIS(R.string.sport_tennis, R.drawable.ic_sport_tennis,
            R.color.cover_tennis_start, R.color.cover_tennis_end,
            new String[]{"Sân cứng", "Sân đất nện", "Sân cỏ nhân tạo"}),
    PICKLEBALL(R.string.sport_pickleball, R.drawable.ic_sport_pickleball,
            R.color.cover_pickleball_start, R.color.cover_pickleball_end,
            new String[]{"Sân trong nhà", "Sân ngoài trời"});

    public final int labelRes;
    public final int iconRes;
    public final int coverStartColor;
    public final int coverEndColor;
    /** Các loại sân gợi ý khi chủ sân tạo sân của môn này. */
    public final String[] courtTypes;

    Sport(int labelRes, int iconRes, int coverStartColor, int coverEndColor, String[] courtTypes) {
        this.labelRes = labelRes;
        this.iconRes = iconRes;
        this.coverStartColor = coverStartColor;
        this.coverEndColor = coverEndColor;
        this.courtTypes = courtTypes;
    }
}
