package vn.edu.hau.sporthub.ui.owner;

import android.graphics.Bitmap;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.hau.sporthub.R;
import vn.edu.hau.sporthub.data.model.Court;
import vn.edu.hau.sporthub.data.repository.ResultCallback;
import vn.edu.hau.sporthub.ui.auth.AuthErrors;
import vn.edu.hau.sporthub.ui.common.UiState;
import vn.edu.hau.sporthub.util.CourtQr;
import vn.edu.hau.sporthub.util.QrImage;
import vn.edu.hau.sporthub.util.ServiceLocator;

/** Màn "Mã QR của sân": đọc sân một lần, sinh ảnh QR một lần và giữ lại qua xoay màn hình. */
public class CourtQrViewModel extends ViewModel {
    /** Đủ nét khi in khổ A5 mà file PNG vẫn nhỏ. */
    static final int QR_SIZE_PX = 768;

    private final MutableLiveData<UiState<Court>> court = new MutableLiveData<>();
    /** Ảnh PNG đã ghi xong để chia sẻ, dùng một lần: màn hình gọi shareHandled() sau khi mở bảng chia sẻ. */
    private final MutableLiveData<UiState<File>> share = new MutableLiveData<>();
    /** Ghi file không được chạy trên luồng giao diện (lint ThreadConstraint), nên dùng một luồng riêng. */
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private String courtId;
    private Bitmap qr;

    public LiveData<UiState<Court>> court() {
        return court;
    }

    public void start(String id) {
        if (id == null || id.isEmpty()) {
            court.setValue(UiState.error(R.string.court_qr_gone)); // thiếu mã sân: không đọc Firestore
            return;
        }
        if (id.equals(courtId)) {
            return; // xoay màn hình: giữ dữ liệu cũ
        }
        courtId = id;
        load();
    }

    public LiveData<UiState<File>> share() {
        return share;
    }

    /** Ghi ảnh QR ra cacheDir/qr/{courtId}.png trên luồng nền rồi báo qua share(). */
    public void prepareShare(File cacheDir) {
        UiState<File> s = share.getValue();
        if (s != null && s.status == UiState.Status.LOADING) {
            return;
        }
        Bitmap bmp = qr();
        if (bmp == null) {
            share.setValue(UiState.error(R.string.err_share_failed));
            return;
        }
        share.setValue(UiState.loading());
        File dir = new File(cacheDir, "qr");
        File file = new File(dir, courtId + ".png");
        io.execute(() -> {
            try {
                if (!dir.isDirectory() && !dir.mkdirs()) {
                    throw new IOException("mkdirs");
                }
                try (OutputStream out = new FileOutputStream(file)) {
                    if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw new IOException("compress");
                    }
                }
                share.postValue(UiState.success(file));
            } catch (IOException e) {
                share.postValue(UiState.error(R.string.err_share_failed));
            }
        });
    }

    public void shareHandled() {
        share.setValue(null);
    }

    public void retry() {
        load();
    }

    public String courtId() {
        return courtId;
    }

    public String content() {
        return CourtQr.encode(courtId);
    }

    /** Ảnh QR, sinh lần đầu khi cần. */
    public Bitmap qr() {
        if (qr == null) {
            qr = QrImage.generate(content(), QR_SIZE_PX);
        }
        return qr;
    }

    private void load() {
        court.setValue(UiState.loading());
        ServiceLocator.courts().get(courtId, ResultCallback.of(c -> {
            if (c == null || c.visibility() == Court.Visibility.DELETED) {
                court.setValue(UiState.error(R.string.court_qr_gone));
            } else {
                court.setValue(UiState.success(c));
            }
        }, e -> court.setValue(UiState.error(AuthErrors.messageFor(e)))));
    }

    @Override
    protected void onCleared() {
        io.shutdown();
    }
}
