package vn.edu.hau.sporthub.data.model;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import vn.edu.hau.sporthub.R;

/** Các môn thể thao. Trên Firestore lưu bằng key chữ thường; kèm chữ, biểu tượng và màu bìa minh họa. */
public enum Sport {
    FOOTBALL("football", R.string.sport_football, R.drawable.ic_sport_football,
            R.color.cover_football_start, R.color.cover_football_end),
    BADMINTON("badminton", R.string.sport_badminton, R.drawable.ic_sport_badminton,
            R.color.cover_badminton_start, R.color.cover_badminton_end),
    PICKLEBALL("pickleball", R.string.sport_pickleball, R.drawable.ic_sport_pickleball,
            R.color.cover_pickleball_start, R.color.cover_pickleball_end),
    TENNIS("tennis", R.string.sport_tennis, R.drawable.ic_sport_tennis,
            R.color.cover_tennis_start, R.color.cover_tennis_end);

    private final String key;
    @StringRes public final int labelRes;
    @DrawableRes public final int iconRes;
    @ColorRes public final int coverStart;
    @ColorRes public final int coverEnd;

    Sport(String key, int labelRes, int iconRes, int coverStart, int coverEnd) {
        this.key = key;
        this.labelRes = labelRes;
        this.iconRes = iconRes;
        this.coverStart = coverStart;
        this.coverEnd = coverEnd;
    }

    public String key() {
        return key;
    }

    @Nullable
    public static Sport fromKey(@Nullable String key) {
        for (Sport s : values()) {
            if (s.key.equals(key)) {
                return s;
            }
        }
        return null;
    }
}
