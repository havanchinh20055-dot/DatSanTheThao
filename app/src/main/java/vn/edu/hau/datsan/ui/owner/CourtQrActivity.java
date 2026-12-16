package vn.edu.hau.datsan.ui.owner;

import android.Manifest;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.Normalizer;

import vn.edu.hau.datsan.R;
import vn.edu.hau.datsan.data.model.Court;
import vn.edu.hau.datsan.ui.common.EdgeInsets;
import vn.edu.hau.datsan.util.QrPayload;
import vn.edu.hau.datsan.util.QrUtils;
import vn.edu.hau.datsan.util.ServiceLocator;
import vn.edu.hau.datsan.util.SessionManager;

/** Mã QR cố định của sân: xem, lưu ảnh vào máy (Pictures/DatSan) và chia sẻ để in. */
public class CourtQrActivity extends AppCompatActivity {
    private static final String EXTRA_COURT_ID = "court_id";
    private static final int POSTER_W = 1200;
    private static final int POSTER_H = 1560;

    private Court court;
    private Bitmap qr;

    private final ActivityResultLauncher<String> askWrite = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) save();
                else snack(R.string.court_qr_save_denied);
            });

    public static void start(Context ctx, long courtId) {
        ctx.startActivity(new Intent(ctx, CourtQrActivity.class).putExtra(EXTRA_COURT_ID, courtId));
    }

    @Override
    protected void onCreate(Bundle state) {
        EdgeToEdge.enable(this);
        super.onCreate(state);
        setContentView(R.layout.activity_court_qr);
        EdgeInsets.padSystemBars(findViewById(R.id.topBar), true, false);
        EdgeInsets.padSystemBars(findViewById(R.id.content), false, true);

        court = ServiceLocator.courts().findById(getIntent().getLongExtra(EXTRA_COURT_ID, -1));
        if (court == null || court.deleted || court.ownerId != new SessionManager(this).userId()) {
            finish();
            return;
        }
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.courtName)).setText(court.name);
        findViewById(R.id.closedPill).setVisibility(court.open ? View.GONE : View.VISIBLE);
        qr = QrUtils.generate(payload(), 720);
        ImageView img = findViewById(R.id.qrImage);
        img.setImageBitmap(qr);
        img.setContentDescription(getString(R.string.court_qr_desc, court.name));
        findViewById(R.id.saveButton).setOnClickListener(v -> onSaveClicked());
        findViewById(R.id.shareButton).setOnClickListener(v -> share());
    }

    private String payload() {
        return QrPayload.encode(court.id, court.qrToken);
    }

    private void onSaveClicked() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            askWrite.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            return;
        }
        save();
    }

    private void save() {
        Bitmap poster = poster(this, court.name, payload());
        String name = fileName() + ".png";
        boolean ok;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ok = saveMediaStore(poster, name);
        } else {
            ok = saveLegacy(poster, name);
        }
        poster.recycle();
        snack(ok ? R.string.court_qr_saved : R.string.court_qr_save_failed);
    }

    private boolean saveMediaStore(Bitmap poster, String name) {
        ContentResolver cr = getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DatSan");
        v.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        if (uri == null) return false;
        try (OutputStream os = cr.openOutputStream(uri)) {
            if (os == null || !poster.compress(Bitmap.CompressFormat.PNG, 100, os)) throw new IOException();
        } catch (IOException e) {
            cr.delete(uri, null, null);
            return false;
        }
        ContentValues done = new ContentValues();
        done.put(MediaStore.Images.Media.IS_PENDING, 0);
        cr.update(uri, done, null, null);
        return true;
    }

    @SuppressWarnings("deprecation")
    private boolean saveLegacy(Bitmap poster, String name) {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "DatSan");
        if (!dir.isDirectory() && !dir.mkdirs()) return false;
        File f = new File(dir, name);
        try (OutputStream os = new FileOutputStream(f)) {
            if (!poster.compress(Bitmap.CompressFormat.PNG, 100, os)) return false;
        } catch (IOException e) {
            return false;
        }
        MediaScannerConnection.scanFile(this, new String[]{f.getAbsolutePath()}, new String[]{"image/png"}, null);
        return true;
    }

    private void share() {
        File dir = new File(getCacheDir(), "shared");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            snack(R.string.court_qr_share_failed);
            return;
        }
        File f = new File(dir, fileName() + ".png");
        Bitmap poster = poster(this, court.name, payload());
        try (OutputStream os = new FileOutputStream(f)) {
            poster.compress(Bitmap.CompressFormat.PNG, 100, os);
        } catch (IOException e) {
            snack(R.string.court_qr_share_failed);
            return;
        } finally {
            poster.recycle();
        }
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", f);
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_TEXT, getString(R.string.court_qr_share_text, court.name))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri(court.name, uri));
        startActivity(Intent.createChooser(send, getString(R.string.court_qr_share)));
    }

    /** Tên file không dấu, an toàn: "DatSan_QR_san-bong-hoang-mai-san-1_3". */
    private String fileName() {
        String ascii = Normalizer.normalize(court.name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return "DatSan_QR_" + ascii + "_" + court.id;
    }

    /** Ảnh để in: tên sân ở trên, mã QR lớn ở giữa, lời nhắc ở dưới, nền trắng. */
    static Bitmap poster(Context ctx, String courtName, String payload) {
        Bitmap out = Bitmap.createBitmap(POSTER_W, POSTER_H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(Color.WHITE);
        Typeface bold = ResourcesCompat.getFont(ctx, R.font.be_vietnam_pro_extrabold);
        Typeface regular = ResourcesCompat.getFont(ctx, R.font.be_vietnam_pro_medium);
        int accent = 0xFF16A34A;

        TextPaint brand = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        brand.setTypeface(bold);
        brand.setTextSize(44);
        brand.setColor(accent);
        brand.setTextAlign(Paint.Align.CENTER);
        c.drawText(ctx.getString(R.string.app_name), POSTER_W / 2f, 120, brand);

        TextPaint title = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        title.setTypeface(bold);
        title.setTextSize(68);
        title.setColor(0xFF14231A);
        StaticLayout titleLayout = StaticLayout.Builder.obtain(courtName, 0, courtName.length(), title, POSTER_W - 160)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(2)
                .setEllipsize(android.text.TextUtils.TruncateAt.END).build();
        c.save();
        c.translate(80, 160);
        titleLayout.draw(c);
        c.restore();

        int qrSize = 920;
        int qrTop = 160 + titleLayout.getHeight() + 50;
        Bitmap qr = QrUtils.generate(payload, qrSize);
        c.drawBitmap(qr, (POSTER_W - qrSize) / 2f, qrTop, null);
        qr.recycle();

        TextPaint note = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        note.setTypeface(regular);
        note.setTextSize(40);
        note.setColor(0xFF5B6B61);
        note.setTextAlign(Paint.Align.CENTER);
        c.drawText(ctx.getString(R.string.court_qr_poster_note), POSTER_W / 2f, qrTop + qrSize + 80, note);
        return out;
    }

    private void snack(int res) {
        Snackbar.make(findViewById(R.id.root), res, Snackbar.LENGTH_LONG).show();
    }
}
