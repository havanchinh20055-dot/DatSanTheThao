package vn.edu.hau.datsan.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Tạo ảnh mã QR và đọc mã QR từ ảnh trong thư viện. */
public final class QrUtils {
    /** Cạnh dài nhất khi giải mã ảnh: đủ rõ cho mã QR, không tốn bộ nhớ. */
    private static final int DECODE_MAX_SIDE = 1600;

    private QrUtils() {
    }

    /** Ảnh vuông đen trắng, có viền trắng 2 ô để máy quét dễ nhận. */
    public static Bitmap generate(String text, int sizePx) {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        BitMatrix m;
        try {
            m = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
        } catch (WriterException e) {
            throw new IllegalArgumentException("Không tạo được mã QR", e);
        }
        int w = m.getWidth();
        int h = m.getHeight();
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) pixels[row + x] = m.get(x, y) ? Color.BLACK : Color.WHITE;
        }
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        bmp.setPixels(pixels, 0, w, 0, 0, w, h);
        return bmp;
    }

    /** @return nội dung mã QR, hoặc null nếu ảnh không đọc được hay không có mã. */
    public static String decodeFromUri(Context ctx, Uri uri) {
        Bitmap bmp = load(ctx, uri);
        if (bmp == null) return null;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] pixels = new int[w * h];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);
        bmp.recycle();
        LuminanceSource src = new RGBLuminanceSource(w, h, pixels);
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        MultiFormatReader reader = new MultiFormatReader();
        reader.setHints(hints);
        Result r = tryDecode(reader, new BinaryBitmap(new HybridBinarizer(src)));
        if (r == null) r = tryDecode(reader, new BinaryBitmap(new GlobalHistogramBinarizer(src)));
        if (r == null) r = tryDecode(reader, new BinaryBitmap(new HybridBinarizer(src.invert())));
        return r == null ? null : r.getText();
    }

    private static Result tryDecode(MultiFormatReader reader, BinaryBitmap bitmap) {
        try {
            return reader.decodeWithState(bitmap);
        } catch (NotFoundException e) {
            return null;
        } finally {
            reader.reset();
        }
    }

    private static Bitmap load(Context ctx, Uri uri) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        } catch (IOException | SecurityException e) {
            return null;
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > DECODE_MAX_SIDE) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            return BitmapFactory.decodeStream(in, null, opts);
        } catch (IOException | SecurityException e) {
            return null;
        }
    }
}
