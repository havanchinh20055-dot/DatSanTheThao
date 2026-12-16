package vn.edu.hau.datsan.ui.owner;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Amenity;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.data.model.Sport;
import vn.edu.hau.datsan.ui.common.CourtCover;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.ui.common.Forms;
import vn.edu.hau.datsan.util.ImageStore;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Thêm / sửa sân: ảnh, tên, môn, loại sân, địa chỉ, quận, giá, tiện ích; xoá sân (khi sửa). */
public class CourtEditActivity extends AppCompatActivity {
    public static final String EXTRA_COURT_ID = "court_id";
    /** Thông điệp trả về để màn danh sách hiện Snackbar. */
    public static final String EXTRA_MESSAGE = "message";
    private static final String STATE_IMAGE = "image";
    private static final String STATE_SPORT = "sport";
    private static final String STATE_TYPE = "type";
    private static final String STATE_AMENITIES = "amenities";
    private static final String STATE_SNAPSHOT = "snapshot";

    private Court court;
    private boolean isNew;
    /** Ảnh đang hiển thị (có thể là ảnh mới chép, ảnh cũ của sân, hoặc null). */
    private String imagePath;
    private String snapshot;

    private CourtCover cover;
    private View removePhotoButton;
    private ChipGroup sportGroup;
    private ChipGroup typeGroup;
    private ChipGroup amenityGroup;
    private TextView sportError;
    private TextView typeError;
    private TextInputLayout nameLayout;
    private TextInputLayout addressLayout;
    private TextInputLayout districtLayout;
    private TextInputLayout priceNormalLayout;
    private TextInputLayout pricePeakLayout;
    private MaterialAutoCompleteTextView districtInput;
    private NestedScrollView scroll;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    public static Intent intentNew(Context ctx) {
        return new Intent(ctx, CourtEditActivity.class);
    }

    public static Intent intentEdit(Context ctx, long courtId) {
        return new Intent(ctx, CourtEditActivity.class).putExtra(EXTRA_COURT_ID, courtId);
    }

    @Override
    protected void onCreate(Bundle state) {
        EdgeToEdge.enable(this);
        super.onCreate(state);
        setContentView(R.layout.activity_court_edit);
        EdgeInsets.padSystemBars(findViewById(R.id.topBar), true, false);
        EdgeInsets.padSystemBars(findViewById(R.id.bottomBar), false, true);

        long ownerId = new SessionManager(this).userId();
        long id = getIntent().getLongExtra(EXTRA_COURT_ID, -1);
        isNew = id <= 0;
        if (isNew) {
            court = new Court();
            court.ownerId = ownerId;
            court.sport = Sport.FOOTBALL;
            court.open = true;
        } else {
            court = ServiceLocator.courts().findById(id);
            if (court == null || court.deleted || court.ownerId != ownerId) {
                finish();
                return;
            }
        }
        bindViews();
        fill(court);
        snapshot = isNew ? "" : formState(court.imagePath);
        imagePath = court.imagePath;
        if (state != null) restore(state);
        updateCover();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmLeave();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(STATE_IMAGE, imagePath);
        out.putString(STATE_SNAPSHOT, snapshot);
        Sport s = selectedSport();
        if (s != null) out.putString(STATE_SPORT, s.name());
        out.putString(STATE_TYPE, selectedType());
        out.putString(STATE_AMENITIES, Amenity.join(selectedAmenities()));
    }

    /** Chip tạo bằng code không tự lưu trạng thái khi xoay màn hình: khôi phục tay. */
    private void restore(Bundle state) {
        imagePath = state.getString(STATE_IMAGE);
        snapshot = state.getString(STATE_SNAPSHOT, snapshot);
        String sport = state.getString(STATE_SPORT);
        if (sport != null) {
            Sport s = Sport.valueOf(sport);
            for (int i = 0; i < sportGroup.getChildCount(); i++) {
                Chip chip = (Chip) sportGroup.getChildAt(i);
                chip.setChecked(chip.getTag() == s);
            }
            showTypes(s, state.getString(STATE_TYPE));
        }
        List<Amenity> amenities = Amenity.parse(state.getString(STATE_AMENITIES));
        for (int i = 0; i < amenityGroup.getChildCount(); i++) {
            Chip chip = (Chip) amenityGroup.getChildAt(i);
            chip.setChecked(amenities.contains((Amenity) chip.getTag()));
        }
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        super.onDestroy();
    }

    private void bindViews() {
        ((TextView) findViewById(R.id.title)).setText(isNew ? R.string.court_add_title : R.string.court_edit_title);
        findViewById(R.id.backButton).setOnClickListener(v -> confirmLeave());
        View delete = findViewById(R.id.deleteButton);
        delete.setVisibility(isNew ? View.GONE : View.VISIBLE);
        delete.setOnClickListener(v -> confirmDelete());

        scroll = findViewById(R.id.scroll);
        cover = findViewById(R.id.cover);
        removePhotoButton = findViewById(R.id.removePhotoButton);
        findViewById(R.id.pickPhotoButton).setOnClickListener(v -> pickPhoto.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        removePhotoButton.setOnClickListener(v -> {
            discardNewImage();
            imagePath = null;
            updateCover();
        });

        nameLayout = findViewById(R.id.nameLayout);
        addressLayout = findViewById(R.id.addressLayout);
        districtLayout = findViewById(R.id.districtLayout);
        priceNormalLayout = findViewById(R.id.priceNormalLayout);
        pricePeakLayout = findViewById(R.id.pricePeakLayout);
        districtInput = findViewById(R.id.districtInput);
        districtInput.setSimpleItems(getResources().getStringArray(R.array.districts_hanoi));
        districtInput.setOnItemClickListener((p, v, pos, idd) -> districtLayout.setError(null));
        Forms.clearErrorsOnEdit(nameLayout, addressLayout, priceNormalLayout, pricePeakLayout);
        groupThousands(priceNormalLayout.getEditText());
        groupThousands(pricePeakLayout.getEditText());

        sportError = findViewById(R.id.sportError);
        typeError = findViewById(R.id.typeError);
        sportGroup = findViewById(R.id.sportGroup);
        typeGroup = findViewById(R.id.typeGroup);
        amenityGroup = findViewById(R.id.amenityGroup);
        for (Sport s : Sport.values()) {
            Chip chip = chip(getString(s.labelRes), s.iconRes);
            chip.setTag(s);
            sportGroup.addView(chip);
        }
        sportGroup.setOnCheckedStateChangeListener((g, ids) -> {
            sportError.setVisibility(View.GONE);
            Sport s = selectedSport();
            if (s == null) return;
            showTypes(s, selectedType());
            updateCover();
        });
        typeGroup.setOnCheckedStateChangeListener((g, ids) -> typeError.setVisibility(View.GONE));
        for (Amenity a : Amenity.values()) {
            Chip chip = chip(getString(a.labelRes), a.iconRes);
            chip.setTag(a);
            amenityGroup.addView(chip);
        }
        findViewById(R.id.saveButton).setOnClickListener(v -> save());
    }

    private Chip chip(String label, int icon) {
        Chip c = new Chip(this);
        c.setId(View.generateViewId());
        c.setSaveEnabled(false);
        c.setText(label);
        c.setCheckable(true);
        if (icon != 0) {
            c.setChipIconResource(icon);
            c.setChipIconVisible(true);
            c.setChipIconSize(getResources().getDisplayMetrics().density * 18);
        }
        return c;
    }

    private void fill(Court c) {
        Forms.setText(nameLayout, c.name);
        Forms.setText(addressLayout, c.address);
        if (c.district != null) districtInput.setText(c.district, false);
        if (!isNew) {
            Forms.setText(priceNormalLayout, CourtForm.groupDigits(String.valueOf(c.priceNormal)));
            Forms.setText(pricePeakLayout, CourtForm.groupDigits(String.valueOf(c.pricePeak)));
        }
        for (int i = 0; i < sportGroup.getChildCount(); i++) {
            Chip chip = (Chip) sportGroup.getChildAt(i);
            if (chip.getTag() == c.sport) chip.setChecked(true);
        }
        showTypes(c.sport, c.courtType);
        for (int i = 0; i < amenityGroup.getChildCount(); i++) {
            Chip chip = (Chip) amenityGroup.getChildAt(i);
            chip.setChecked(c.amenities.contains((Amenity) chip.getTag()));
        }
    }

    /** Hiện các loại sân của môn; giữ lựa chọn cũ nếu vẫn hợp lệ (hoặc là loại tự đặt của sân cũ). */
    private void showTypes(Sport sport, String keep) {
        typeGroup.removeAllViews();
        List<String> types = new ArrayList<>(Arrays.asList(sport.courtTypes));
        if (keep != null && !types.contains(keep) && sport == court.sport && keep.equals(court.courtType)) {
            types.add(keep);
        }
        for (String t : types) {
            Chip chip = chip(t, 0);
            chip.setChipIconVisible(false);
            chip.setTag(t);
            typeGroup.addView(chip);
            if (t.equals(keep)) chip.setChecked(true);
        }
    }

    private Sport selectedSport() {
        int id = sportGroup.getCheckedChipId();
        return id == View.NO_ID ? null : (Sport) findViewById(id).getTag();
    }

    private String selectedType() {
        int id = typeGroup.getCheckedChipId();
        return id == View.NO_ID ? null : (String) findViewById(id).getTag();
    }

    private List<Amenity> selectedAmenities() {
        List<Amenity> list = new ArrayList<>();
        for (int i = 0; i < amenityGroup.getChildCount(); i++) {
            Chip chip = (Chip) amenityGroup.getChildAt(i);
            if (chip.isChecked()) list.add((Amenity) chip.getTag());
        }
        return list;
    }

    private void updateCover() {
        Court preview = new Court();
        Sport s = selectedSport();
        preview.sport = s == null ? court.sport : s;
        preview.imagePath = imagePath;
        cover.setCourt(preview);
        removePhotoButton.setVisibility(imagePath == null ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.pickPhotoButton)).setText(
                imagePath == null ? R.string.court_photo_pick : R.string.court_photo_change);
    }

    private void onPhotoPicked(Uri uri) {
        if (uri == null) return;
        Context app = getApplicationContext();
        findViewById(R.id.pickPhotoButton).setEnabled(false);
        io.execute(() -> {
            String path = ImageStore.copyToInternal(app, uri);
            main.post(() -> {
                if (isDestroyed()) {
                    ImageStore.delete(app, path);
                    return;
                }
                findViewById(R.id.pickPhotoButton).setEnabled(true);
                if (path == null) {
                    Snackbar.make(findViewById(R.id.root), R.string.court_photo_failed, Snackbar.LENGTH_LONG)
                            .setAnchorView(R.id.bottomBar).show();
                    return;
                }
                discardNewImage();
                imagePath = path;
                updateCover();
            });
        });
    }

    /** Xoá ảnh vừa chép trong lần sửa này (không đụng ảnh gốc của sân). */
    private void discardNewImage() {
        if (imagePath != null && !imagePath.equals(court.imagePath)) ImageStore.delete(this, imagePath);
    }

    /** Tự chèn dấu chấm ngăn cách hàng nghìn khi gõ giá. */
    private static void groupThousands(EditText e) {
        e.addTextChangedListener(new TextWatcher() {
            private boolean busy;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (busy) return;
                String grouped = CourtForm.groupDigits(s.toString());
                if (grouped.equals(s.toString())) return;
                busy = true;
                s.replace(0, s.length(), grouped);
                busy = false;
            }
        });
    }

    private String formState() {
        return formState(imagePath);
    }

    private String formState(String image) {
        return Forms.text(nameLayout) + '|' + selectedSport() + '|' + selectedType() + '|'
                + Forms.text(addressLayout) + '|' + districtInput.getText() + '|'
                + Forms.text(priceNormalLayout) + '|' + Forms.text(pricePeakLayout) + '|'
                + selectedAmenities() + '|' + image;
    }

    private boolean dirty() {
        if (isNew) {
            return !Forms.text(nameLayout).isEmpty() || !Forms.text(addressLayout).isEmpty()
                    || districtInput.getText().length() > 0 || !Forms.text(priceNormalLayout).isEmpty()
                    || !Forms.text(pricePeakLayout).isEmpty() || imagePath != null
                    || selectedType() != null || !selectedAmenities().isEmpty();
        }
        return !formState().equals(snapshot);
    }

    private void confirmLeave() {
        if (!dirty()) {
            discardNewImage();
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.discard_title)
                .setMessage(R.string.discard_msg)
                .setNegativeButton(R.string.discard_keep, null)
                .setPositiveButton(R.string.discard_confirm, (d, w) -> {
                    discardNewImage();
                    finish();
                })
                .show();
    }

    private void save() {
        String name = Forms.text(nameLayout);
        String address = Forms.text(addressLayout);
        String district = districtInput.getText().toString().trim();
        String normal = Forms.text(priceNormalLayout);
        String peak = Forms.text(pricePeakLayout);
        Sport sport = selectedSport();
        String type = selectedType();
        Map<CourtForm.Field, CourtForm.Error> errors =
                CourtForm.validate(name, sport, type, address, district, normal, peak);
        showErrors(errors);
        if (!errors.isEmpty()) return;

        String oldImage = court.imagePath;
        court.name = name.trim();
        court.sport = sport;
        court.courtType = type;
        court.address = address.trim();
        court.district = district;
        court.priceNormal = CourtForm.parsePrice(normal);
        court.pricePeak = CourtForm.parsePrice(peak);
        court.amenities = selectedAmenities();
        court.imagePath = imagePath;
        if (isNew) {
            ServiceLocator.courts().insert(court);
        } else {
            ServiceLocator.courts().update(court);
        }
        if (oldImage != null && !oldImage.equals(imagePath)) ImageStore.delete(this, oldImage);
        finishWith(getString(isNew ? R.string.court_added : R.string.court_saved, court.name));
    }

    private void showErrors(Map<CourtForm.Field, CourtForm.Error> errors) {
        Forms.error(nameLayout, msg(errors.get(CourtForm.Field.NAME), R.string.err_court_name));
        Forms.error(addressLayout, msg(errors.get(CourtForm.Field.ADDRESS), R.string.err_court_address));
        Forms.error(districtLayout, msg(errors.get(CourtForm.Field.DISTRICT), R.string.err_court_district));
        Forms.error(priceNormalLayout, msg(errors.get(CourtForm.Field.PRICE_NORMAL), R.string.err_price_required));
        Forms.error(pricePeakLayout, msg(errors.get(CourtForm.Field.PRICE_PEAK), R.string.err_price_required));
        sportError.setVisibility(errors.containsKey(CourtForm.Field.SPORT) ? View.VISIBLE : View.GONE);
        typeError.setVisibility(errors.containsKey(CourtForm.Field.TYPE) ? View.VISIBLE : View.GONE);
        if (errors.isEmpty()) return;
        View first;
        switch (errors.keySet().iterator().next()) {
            case NAME: first = nameLayout; break;
            case SPORT: first = sportGroup; break;
            case TYPE: first = typeGroup; break;
            case ADDRESS: first = addressLayout; break;
            case DISTRICT: first = districtLayout; break;
            case PRICE_NORMAL: first = priceNormalLayout; break;
            default: first = pricePeakLayout; break;
        }
        scroll.post(() -> {
            scroll.smoothScrollTo(0, Math.max(0, first.getTop() - dp(56)));
            if (first instanceof TextInputLayout && ((TextInputLayout) first).getEditText() != null
                    && first != districtLayout) {
                ((TextInputLayout) first).getEditText().requestFocus();
            }
        });
    }

    private String msg(CourtForm.Error e, int requiredRes) {
        if (e == null) return null;
        switch (e) {
            case TOO_LONG: return getString(R.string.err_court_name_long, CourtForm.NAME_MAX);
            case INVALID_PRICE: return getString(R.string.err_price_invalid);
            case TOO_HIGH: return getString(R.string.err_price_too_high);
            case PEAK_BELOW_NORMAL: return getString(R.string.err_peak_below_normal);
            default: return getString(requiredRes);
        }
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.court_delete_title)
                .setMessage(R.string.court_delete_msg)
                .setNegativeButton(R.string.keep, null)
                .setPositiveButton(R.string.court_delete, (d, w) -> {
                    if (ServiceLocator.courts().softDelete(court.id, LocalDateTime.now())) {
                        discardNewImage();
                        finishWith(getString(R.string.court_deleted, court.name));
                    } else {
                        explainCannotDelete();
                    }
                })
                .show();
    }

    private void explainCannotDelete() {
        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.court_delete_blocked_title)
                .setMessage(court.open ? R.string.court_delete_blocked_msg : R.string.court_delete_blocked_closed_msg);
        if (court.open) {
            b.setNegativeButton(R.string.later, null)
                    .setPositiveButton(R.string.court_close_instead, (d, w) -> {
                        ServiceLocator.courts().setOpen(court.id, false);
                        discardNewImage();
                        finishWith(getString(R.string.court_closed_msg));
                    });
        } else {
            b.setPositiveButton(R.string.ok, null);
        }
        b.show();
    }

    private void finishWith(String message) {
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_MESSAGE, message));
        finish();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
