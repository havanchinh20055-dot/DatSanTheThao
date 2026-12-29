package vn.edu.hau.sporthub.ui.scan;

import android.Manifest;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Animatable;
import android.media.Image;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Booking;
import vn.edu.hau.sporthub.databinding.DialogCheckinCodeBinding;
import vn.edu.hau.sporthub.databinding.FragmentScanBinding;
import vn.edu.hau.sporthub.ui.common.CheckInText;
import vn.edu.hau.sporthub.ui.common.SimpleTextWatcher;
import vn.edu.hau.sporthub.ui.common.SystemBarInsets;
import vn.edu.hau.sporthub.util.CheckInCode;
import vn.edu.hau.sporthub.util.TimeUtils;

/**
 * Quét mã QR dán tại sân để check-in (Kế hoạch màn 7).
 *
 * Luồng camera: CameraX đưa từng khung hình vào ImageAnalysis trên một luồng riêng; mỗi khung được đưa cho
 * ML Kit (chỉ tìm mã QR, mô hình nằm sẵn trong app nên chạy cả khi mất mạng). STRATEGY_KEEP_ONLY_LATEST bỏ
 * các khung cũ khi ML Kit chưa xử lý xong, nên không bị dồn hàng. Đọc được mã đầu tiên thì dừng phân tích.
 */
public class ScanFragment extends Fragment {
    private FragmentScanBinding binding;
    private ScanViewModel viewModel;
    private BarcodeScanner scanner;
    private ExecutorService analysisExecutor;
    private ProcessCameraProvider cameraProvider;
    private ImageAnalysis analysis;
    /** Đã nhận một mã từ camera: các khung hình đang xử lý dở sau đó bị bỏ qua. */
    private final AtomicBoolean handled = new AtomicBoolean(false);
    /** CameraX không khởi tạo được: không thử lại mỗi lần quay lại màn (tránh thông báo nháy). */
    private boolean cameraFailed;
    /** Thẻ kết quả đang hiện, để chỉ chạy hiệu ứng trượt lên khi thẻ vừa xuất hiện. */
    private boolean cardShown;

    private final ActivityResultLauncher<String> askCamera = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                viewModel.onPermissionResult(granted);
                updateCameraState();
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), this::scanImage);

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentScanBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemBarInsets.padBottom(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(ScanViewModel.class);
        scanner = BarcodeScanning.getClient(new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build());
        analysisExecutor = Executors.newSingleThreadExecutor();

        binding.backButton.setOnClickListener(v -> close());
        binding.permissionButton.setOnClickListener(v -> onPermissionButton());
        binding.pickImageButton.setOnClickListener(v -> pickImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        binding.manualCodeButton.setOnClickListener(v -> showCodeDialog());
        viewModel.outcome().observe(getViewLifecycleOwner(), this::render);

        if (!hasCameraPermission() && !viewModel.permissionAsked()) {
            viewModel.markPermissionAsked();
            askCamera.launch(Manifest.permission.CAMERA);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateCameraState(); // quay lại từ Cài đặt sau khi cấp quyền
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Bị từ chối hẳn ("không hỏi lại") thì hệ thống không hiện hộp thoại nữa: phải mở Cài đặt ứng dụng. */
    private boolean mustOpenSettings() {
        return viewModel.permissionDenied() && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA);
    }

    private void onPermissionButton() {
        if (mustOpenSettings()) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", requireContext().getPackageName(), null)));
        } else {
            viewModel.markPermissionAsked();
            askCamera.launch(Manifest.permission.CAMERA);
        }
    }

    private void updateCameraState() {
        if (binding == null) {
            return;
        }
        boolean granted = hasCameraPermission();
        if (!granted) {
            showCameraMessage(R.string.scan_no_permission, true);
        } else if (cameraProvider == null && !cameraFailed) {
            binding.permissionBox.setVisibility(View.GONE);
            startCamera();
        }
        updateOverlay();
    }

    private void showCameraMessage(int textRes, boolean withButton) {
        if (textRes == R.string.scan_no_camera) {
            cameraFailed = true;
        }
        binding.permissionBox.setVisibility(View.VISIBLE);
        binding.permissionText.setText(textRes);
        binding.permissionButton.setVisibility(withButton ? View.VISIBLE : View.GONE);
        binding.permissionButton.setText(mustOpenSettings() ? R.string.scan_open_settings : R.string.scan_grant);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(requireContext());
        future.addListener(() -> {
            if (binding == null) {
                return; // màn hình đã đóng trong lúc chờ
            }
            try {
                cameraProvider = future.get();
            } catch (Exception e) {
                showCameraMessage(R.string.scan_no_camera, false);
                return;
            }
            bindCamera();
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    /** Gắn Preview + ImageAnalysis vào vòng đời của view: CameraX tự tắt camera khi rời màn hình. */
    private void bindCamera() {
        CameraSelector selector;
        try {
            if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                selector = CameraSelector.DEFAULT_BACK_CAMERA;
            } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                selector = CameraSelector.DEFAULT_FRONT_CAMERA;
            } else {
                showCameraMessage(R.string.scan_no_camera, false);
                return;
            }
        } catch (Exception e) {
            showCameraMessage(R.string.scan_no_camera, false);
            return;
        }
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(binding.preview.getSurfaceProvider());
        analysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();
        try {
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(getViewLifecycleOwner(), selector, preview, analysis);
        } catch (Exception e) {
            analysis = null;
            showCameraMessage(R.string.scan_no_camera, false);
            return;
        }
        setAnalyzing(viewModel.isIdle());
        updateOverlay();
    }

    private void setAnalyzing(boolean on) {
        if (analysis == null) {
            return;
        }
        if (on) {
            handled.set(false);
            analysis.setAnalyzer(analysisExecutor, this::analyze);
        } else {
            analysis.clearAnalyzer();
        }
    }

    /**
     * Chạy trên analysisExecutor. ImageProxy phải được close() sau khi ML Kit xử lý xong, nếu không CameraX
     * sẽ không đưa khung hình tiếp theo.
     */
    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyze(@NonNull ImageProxy proxy) {
        Image media = proxy.getImage();
        if (media == null || handled.get()) {
            proxy.close();
            return;
        }
        InputImage input = InputImage.fromMediaImage(media, proxy.getImageInfo().getRotationDegrees());
        // Callback của ML Kit chạy trên luồng chính. Màn hình có thể vừa đóng (scanner đã close) khi khung
        // hình cuối còn trên luồng phân tích: khi đó chỉ trả khung hình lại.
        try {
            scanner.process(input)
                    .addOnSuccessListener(codes -> {
                        String raw = firstValue(codes);
                        if (raw != null && binding != null && handled.compareAndSet(false, true)) {
                            setAnalyzing(false);
                            viewModel.onCode(raw);
                        }
                    })
                    .addOnCompleteListener(t -> proxy.close());
        } catch (RuntimeException e) {
            proxy.close();
        }
    }

    /** Ảnh chọn từ thư viện: cùng scanner ML Kit, chỉ khác nguồn ảnh. */
    private void scanImage(@Nullable Uri uri) {
        if (uri == null || binding == null || !viewModel.isIdle()) {
            return;
        }
        InputImage input;
        try {
            input = InputImage.fromFilePath(requireContext(), uri);
        } catch (IOException e) {
            snack(R.string.scan_no_code_in_image);
            return;
        }
        scanner.process(input)
                .addOnSuccessListener(codes -> {
                    String raw = firstValue(codes);
                    if (binding == null) {
                        return;
                    }
                    if (raw == null) {
                        snack(R.string.scan_no_code_in_image);
                        return;
                    }
                    handled.set(true);
                    setAnalyzing(false);
                    viewModel.onCode(raw);
                })
                .addOnFailureListener(e -> snack(R.string.scan_no_code_in_image));
    }

    /**
     * Hộp nhập mã check-in. Nút Check-in chỉ đóng hộp khi mã đúng định dạng (6 ký tự); sai thì báo ngay dưới ô,
     * không gửi lên mạng. Nút Dán ở cuối ô lấy chữ đang có trong bộ nhớ tạm.
     */
    private void showCodeDialog() {
        if (!viewModel.isIdle()) {
            return;
        }
        DialogCheckinCodeBinding d = DialogCheckinCodeBinding.inflate(getLayoutInflater());
        d.codeLayout.setEndIconOnClickListener(v -> {
            CharSequence clip = clipboardText();
            if (clip != null) {
                d.codeInput.setText(clip.toString().trim());
                d.codeInput.setSelection(d.codeInput.length());
            }
        });
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.checkin_code_title)
                .setView(d.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.booking_check_in, null)
                .create();
        Runnable submit = () -> {
            String code = d.codeInput.getText() == null ? "" : d.codeInput.getText().toString();
            if (CheckInCode.normalize(code) == null) {
                d.codeLayout.setError(getString(R.string.checkin_code_invalid));
                return;
            }
            dialog.dismiss();
            handled.set(true);
            setAnalyzing(false);
            viewModel.onManualCode(code);
        };
        d.codeInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit.run();
                return true;
            }
            return false;
        });
        d.codeInput.addTextChangedListener(new SimpleTextWatcher(() -> d.codeLayout.setError(null)));
        dialog.setOnShowListener(x -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> submit.run()));
        dialog.show();
        d.codeInput.requestFocus();
    }

    @Nullable
    private CharSequence clipboardText() {
        ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null
                || cm.getPrimaryClip().getItemCount() == 0) {
            return null;
        }
        return cm.getPrimaryClip().getItemAt(0).coerceToText(requireContext());
    }

    @Nullable
    private static String firstValue(List<Barcode> codes) {
        for (Barcode b : codes) {
            if (b.getRawValue() != null) {
                return b.getRawValue();
            }
        }
        return null;
    }

    private void render(@Nullable ScanViewModel.Outcome o) {
        updateOverlay();
        if (o == null) {
            hideCard();
            setAnalyzing(true);
            return;
        }
        setAnalyzing(false);
        binding.bottomControls.setVisibility(View.INVISIBLE);
        boolean checking = o.checking;
        binding.resultProgress.setVisibility(checking ? View.VISIBLE : View.GONE);
        binding.resultIcon.setVisibility(checking ? View.GONE : View.VISIBLE);
        binding.resultBody.setVisibility(View.GONE);
        binding.resultButton.setVisibility(checking ? View.GONE : View.VISIBLE);
        if (checking) {
            binding.resultTitle.setText(R.string.scan_checking);
        } else if (o.kind == CheckInResolver.Kind.SUCCESS && o.booking != null) {
            binding.resultIcon.setImageResource(R.drawable.avd_check_success);
            if (binding.resultIcon.getDrawable() instanceof Animatable) {
                ((Animatable) binding.resultIcon.getDrawable()).start();
            }
            binding.resultTitle.setText(R.string.checkin_success);
            binding.resultBody.setVisibility(View.VISIBLE);
            binding.resultBody.setText(getString(R.string.court_meta, o.booking.courtName, timeRange(o.booking)));
            binding.resultButton.setText(R.string.action_done);
            binding.resultButton.setOnClickListener(v -> close());
        } else {
            binding.resultIcon.setImageResource(R.drawable.ic_error_outline);
            binding.resultTitle.setText(message(o));
            binding.resultButton.setText(R.string.action_rescan);
            binding.resultButton.setOnClickListener(v -> viewModel.rescan());
        }
        showCard();
    }

    private String message(ScanViewModel.Outcome o) {
        if (o.kind == null) {
            return getString(o.errorRes);
        }
        switch (o.kind) {
            case WRONG_COURT:
                return getString(R.string.checkin_wrong_court, o.booking == null ? "" : o.booking.courtName);
            case TOO_EARLY:
                if (o.opensAt == null) {
                    return getString(R.string.checkin_too_early, "");
                }
                return getString(R.string.checkin_too_early,
                        CheckInText.opensAt(requireContext(), o.opensAt, LocalDate.now()));
            case ALREADY:
                return getString(R.string.checkin_already);
            case NONE:
                return getString(R.string.checkin_none);
            case WRONG_CODE:
                return getString(R.string.checkin_wrong_code);
            case CANCELLED:
                return getString(R.string.checkin_cancelled);
            case ENDED:
                return getString(R.string.checkin_ended);
            default:
                return getString(R.string.checkin_invalid);
        }
    }

    private String timeRange(Booking b) {
        return getString(R.string.court_hours_range,
                TimeUtils.formatMinute(b.startMinute), TimeUtils.formatMinute(b.endMinute));
    }

    /** Thẻ trượt lên và rõ dần (ViewPropertyAnimator) khi vừa xuất hiện. */
    private void showCard() {
        if (cardShown) {
            return;
        }
        cardShown = true;
        View card = binding.resultCard;
        card.setVisibility(View.VISIBLE);
        card.setAlpha(0f);
        card.setTranslationY(getResources().getDisplayMetrics().density * 48);
        card.animate().alpha(1f).translationY(0f).setDuration(250).start();
    }

    private void hideCard() {
        cardShown = false;
        binding.resultCard.animate().cancel();
        binding.resultCard.setVisibility(View.GONE);
        binding.bottomControls.setVisibility(View.VISIBLE);
    }

    private void updateOverlay() {
        if (binding != null) {
            binding.overlay.setScanning(viewModel.isIdle() && hasCameraPermission() && analysis != null);
        }
    }

    private void snack(int res) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), res, Snackbar.LENGTH_LONG).show();
        }
    }

    private void close() {
        NavHostFragment.findNavController(this).navigateUp();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (analysis != null) {
            analysis.clearAnalyzer();
            analysis = null;
        }
        cameraProvider = null;
        cardShown = false;
        scanner.close();
        analysisExecutor.shutdown();
        binding = null;
    }
}
