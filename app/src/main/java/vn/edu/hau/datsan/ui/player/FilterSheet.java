package vn.edu.hau.datsan.ui.player;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.RangeSlider;

import java.util.List;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Sport;
import vn.edu.hau.datsan.util.MoneyFormat;

/** Bảng lọc trượt từ dưới lên: khoảng giá, chỉ còn trống hôm nay, sắp xếp. */
public class FilterSheet extends BottomSheetDialogFragment {
    public static final String REQUEST = "court_filter";
    static final int PRICE_STEP = 10_000;

    private static final String ARG_LO = "lo";
    private static final String ARG_HI = "hi";
    private static final String K_QUERY = "query";
    private static final String K_SPORT = "sport";
    private static final String K_MIN = "min";
    private static final String K_MAX = "max";
    private static final String K_FREE = "free";
    private static final String K_SORT = "sort";

    private RangeSlider slider;
    private MaterialSwitch freeSwitch;
    private ChipGroup sortChips;
    private TextView priceLabel;
    private int lo;
    private int hi;

    /** lo/hi: giới hạn thanh trượt giá (đã làm tròn theo bước 10.000đ). */
    public static FilterSheet newInstance(CourtFilter f, int lo, int hi) {
        FilterSheet s = new FilterSheet();
        Bundle b = pack(f);
        b.putInt(ARG_LO, lo);
        b.putInt(ARG_HI, hi);
        s.setArguments(b);
        return s;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.sheet_filter, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        Bundle args = requireArguments();
        lo = args.getInt(ARG_LO);
        hi = args.getInt(ARG_HI);
        CourtFilter f = new CourtFilter();
        unpack(args, f);

        priceLabel = v.findViewById(R.id.priceLabel);
        slider = v.findViewById(R.id.priceSlider);
        freeSwitch = v.findViewById(R.id.freeSwitch);
        sortChips = v.findViewById(R.id.sortChips);

        slider.setValueFrom(lo);
        slider.setValueTo(hi);
        slider.setStepSize(PRICE_STEP);
        slider.setMinSeparationValue(PRICE_STEP);
        slider.setLabelFormatter(value -> MoneyFormat.compact((long) value));
        slider.addOnChangeListener((s, value, fromUser) -> updatePriceLabel());
        v.findViewById(R.id.freeRow).setOnClickListener(x -> freeSwitch.toggle());
        v.findViewById(R.id.resetButton).setOnClickListener(x -> show(new CourtFilter()));
        v.findViewById(R.id.applyButton).setOnClickListener(x -> apply(f));
        if (state == null) show(f);
        updatePriceLabel();
    }

    private void show(CourtFilter f) {
        float min = clamp(f.minPrice == null ? lo : f.minPrice);
        float max = clamp(f.maxPrice == null ? hi : f.maxPrice);
        if (max - min < PRICE_STEP) {
            min = lo;
            max = hi;
        }
        slider.setValues(min, max);
        freeSwitch.setChecked(f.freeTodayOnly);
        sortChips.check(chipFor(f.sort));
    }

    private float clamp(int v) {
        int snapped = lo + Math.round((v - lo) / (float) PRICE_STEP) * PRICE_STEP;
        return Math.max(lo, Math.min(hi, snapped));
    }

    private void updatePriceLabel() {
        List<Float> vals = slider.getValues();
        priceLabel.setText(getString(R.string.filter_price_range,
                MoneyFormat.compact(vals.get(0).longValue()),
                MoneyFormat.compact(vals.get(1).longValue())));
    }

    private void apply(CourtFilter base) {
        List<Float> vals = slider.getValues();
        int min = vals.get(0).intValue();
        int max = vals.get(1).intValue();
        base.minPrice = min <= lo ? null : min;
        base.maxPrice = max >= hi ? null : max;
        base.freeTodayOnly = freeSwitch.isChecked();
        base.sort = sortFor(sortChips.getCheckedChipId());
        getParentFragmentManager().setFragmentResult(REQUEST, pack(base));
        dismiss();
    }

    private static int chipFor(CourtFilter.Sort s) {
        switch (s) {
            case PRICE_ASC:
                return R.id.sortPriceAsc;
            case PRICE_DESC:
                return R.id.sortPriceDesc;
            case RATING:
                return R.id.sortRating;
            default:
                return R.id.sortDefault;
        }
    }

    private static CourtFilter.Sort sortFor(int chipId) {
        if (chipId == R.id.sortPriceAsc) return CourtFilter.Sort.PRICE_ASC;
        if (chipId == R.id.sortPriceDesc) return CourtFilter.Sort.PRICE_DESC;
        if (chipId == R.id.sortRating) return CourtFilter.Sort.RATING;
        return CourtFilter.Sort.DEFAULT;
    }

    /** Ghi bộ lọc vào Bundle (dùng cho kết quả của bảng lọc và lưu trạng thái màn hình). */
    public static Bundle pack(CourtFilter f) {
        Bundle b = new Bundle();
        b.putString(K_QUERY, f.query);
        b.putString(K_SPORT, f.sport == null ? null : f.sport.name());
        if (f.minPrice != null) b.putInt(K_MIN, f.minPrice);
        if (f.maxPrice != null) b.putInt(K_MAX, f.maxPrice);
        b.putBoolean(K_FREE, f.freeTodayOnly);
        b.putString(K_SORT, f.sort.name());
        return b;
    }

    public static void unpack(Bundle b, CourtFilter f) {
        String q = b.getString(K_QUERY);
        f.query = q == null ? "" : q;
        String sport = b.getString(K_SPORT);
        f.sport = sport == null ? null : Sport.valueOf(sport);
        f.minPrice = b.containsKey(K_MIN) ? b.getInt(K_MIN) : null;
        f.maxPrice = b.containsKey(K_MAX) ? b.getInt(K_MAX) : null;
        f.freeTodayOnly = b.getBoolean(K_FREE);
        String sort = b.getString(K_SORT);
        f.sort = sort == null ? CourtFilter.Sort.DEFAULT : CourtFilter.Sort.valueOf(sort);
    }
}
