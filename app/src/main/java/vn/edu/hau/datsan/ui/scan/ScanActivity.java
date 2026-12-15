package vn.edu.hau.datsan.ui.scan;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeView;
import com.journeyapps.barcodescanner.DefaultDecoderFactory;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.ui.player.CourtDetailActivity;
import vn.edu.hau.datsan.util.QrUtils;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/**
 * Quét mã QR dán tại sân để check-in (spec §6.3): camera hoặc chọn ảnh từ thư viện.
 * Quét một lần rồi dừng; kết quả hiện trong {@link CheckInResultSheet}.
 */
public class ScanActivity extends AppCompatActivity {
    private static final String STATE_ASKED = "asked";

    private BarcodeView barcodeView;
    private ScanOverlayView overlay;
    private View permissionBox;
    private TextView permissionText;
    private TextView permissionButton;
    private View bottomBox;
    private View hint;
    private View root;

    /** Đã hỏi quyền camera ít nhất một lần (để biết khi nào phải mở Cài đặt). */
    private boolean asked;
    /** Đang hiện thẻ kết quả: không quét tiếp. */
    private boolean showingResult;
    private boolean resumed;
    private int navInset;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> askCamera = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                asked = true;
                updateCameraState();
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), this::onImagePicked);

    public static void start(Context ctx) {
        ctx.startActivity(new Intent(ctx, ScanActivity.class));
    }

    @Override
    protected void onCreate(Bundle state) {
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT));
        super.onCreate(state);
        setContentView(R.layout.activity_scan);
        root = findViewById(R.id.root);
        barcodeView = findViewById(R.id.barcodeView);
        overlay = findViewById(R.id.overlay);
        permissionBox = findViewById(R.id.permissionBox);
        permissionText = findViewById(R.id.permissionText);
        permissionButton = findViewById(R.id.permissionButton);
        bottomBox = findViewById(R.id.bottomBox);
        hint = findViewById(R.id.hint);

        barcodeView.setDecoderFactory(new DefaultDecoderFactory(Collections.singletonList(BarcodeFormat.QR_CODE)));
        findViewById(R.id.closeButton).setOnClickListener(v -> finish());
        findViewById(R.id.galleryButton).setOnClickListener(v -> pickImage.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        permissionButton.setOnClickListener(v -> onPermissionButton());

        View topBar = findViewById(R.id.topBar);
        int topPad = topBar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            topBar.setPadding(bars.left + dp(8), topPad + bars.top,
                    bars.right + dp(8), 0);
            navInset = bars.bottom;
            placeAroundFrame();
            return insets;
        });
        overlay.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> placeAroundFrame());
        bottomBox.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> placeAroundFrame());
        permissionBox.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> placeAroundFrame());

        getSupportFragmentManager().setFragmentResultListener(CheckInResultSheet.REQUEST, this,
                (key, result) -> onResultClosed(result));

        if (state != null) asked = state.getBoolean(STATE_ASKED);
        showingResult = getSupportFragmentManager().findFragmentByTag(CheckInResultSheet.TAG) != null;
        if (!hasCamera() && !asked) {
            askCamera.launch(Manifest.permission.CAMERA);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean(STATE_ASKED, asked);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        updateCameraState();
    }

    @Override
    protected void onPause() {
        resumed = false;
        barcodeView.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        super.onDestroy();
    }

    /** Đặt chữ hướng dẫn ngay dưới khung, hộp xin quyền vào giữa khung. */
    private void placeAroundFrame() {
        RectF f = overlay.frame();
        if (f.isEmpty()) return;
        float maxY = root.getHeight() - navInset - bottomBox.getHeight() - dp(16);
        bottomBox.setY(Math.min(f.bottom + dp(28), maxY));
        permissionBox.setY(f.centerY() - permissionBox.getHeight() / 2f);
    }

    private boolean hasCamera() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Bật camera khi có quyền và không có thẻ kết quả; nếu không thì hiện hộp xin quyền. */
    private void updateCameraState() {
        boolean cam = hasCamera();
        permissionBox.setVisibility(cam ? View.GONE : View.VISIBLE);
        hint.setVisibility(cam ? View.VISIBLE : View.INVISIBLE);
        barcodeView.setVisibility(cam ? View.VISIBLE : View.INVISIBLE);
        if (!cam) {
            boolean settings = asked && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA);
            permissionText.setText(settings ? R.string.scan_no_camera_settings : R.string.scan_no_camera);
            permissionButton.setText(settings ? R.string.scan_open_settings : R.string.scan_allow_camera);
            overlay.setScanning(false);
            return;
        }
        if (!resumed) return;
        barcodeView.resume();
        if (showingResult) {
            barcodeView.stopDecoding();
            overlay.setScanning(false);
        } else {
            overlay.setScanning(true);
            barcodeView.decodeSingle(r -> handle(r.getText()));
        }
    }

    private void onPermissionButton() {
        if (asked && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null)));
        } else {
            askCamera.launch(Manifest.permission.CAMERA);
        }
    }

    private void onImagePicked(Uri uri) {
        if (uri == null) return;
        Context app = getApplicationContext();
        io.execute(() -> {
            String text = QrUtils.decodeFromUri(app, uri);
            main.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (text == null) {
                    Snackbar.make(root, R.string.scan_image_no_qr, Snackbar.LENGTH_LONG)
                            .setAnchorView(R.id.galleryButton).show();
                } else {
                    handle(text);
                }
            });
        });
    }

    /** Xử lý nội dung mã vừa đọc: check-in rồi hiện thẻ kết quả. */
    private void handle(String raw) {
        if (showingResult || getSupportFragmentManager().isStateSaved()) return;
        showingResult = true;
        barcodeView.stopDecoding();
        overlay.setScanning(false);
        long userId = new SessionManager(this).userId();
        ScanResolver.Outcome o = ScanResolver.resolve(raw,
                p -> ServiceLocator.courts().findByQr(p),
                courtId -> ServiceLocator.bookings().checkIn(userId, courtId, LocalDateTime.now()));
        if (o.kind == ScanResolver.Kind.SUCCESS) {
            int fx = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS;
            root.performHapticFeedback(fx);
        }
        CheckInResultSheet.newInstance(o).show(getSupportFragmentManager(), CheckInResultSheet.TAG);
    }

    private void onResultClosed(Bundle result) {
        showingResult = false;
        CheckInResultSheet.Action action = CheckInResultSheet.Action.valueOf(
                result.getString(CheckInResultSheet.KEY_ACTION));
        if (action == CheckInResultSheet.Action.DONE) {
            finish();
        } else if (action == CheckInResultSheet.Action.BOOK) {
            CourtDetailActivity.start(this, result.getLong(CheckInResultSheet.KEY_COURT));
            finish();
        } else {
            updateCameraState();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
