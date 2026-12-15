package vn.edu.hau.datsan.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/** Ảnh sân: chép ảnh người dùng chọn vào bộ nhớ riêng của app (thu nhỏ, xoay đúng chiều). */
public final class ImageStore {
    private static final String DIR = "courts";
    /** Cạnh dài nhất của ảnh lưu: đủ nét cho ảnh bìa toàn màn hình. */
    private static final int MAX_SIDE = 1600;

    private ImageStore() {
    }

    /** @return đường dẫn tuyệt đối của ảnh JPEG mới, hoặc null nếu không đọc được ảnh. */
    public static String copyToInternal(Context ctx, Uri uri) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        } catch (IOException | SecurityException e) {
            return null;
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (opts.inSampleSize * 2) >= MAX_SIDE) {
            opts.inSampleSize *= 2;
        }
        Bitmap bmp;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            bmp = in == null ? null : BitmapFactory.decodeStream(in, null, opts);
        } catch (IOException | SecurityException e) {
            return null;
        }
        if (bmp == null) return null;
        bmp = scaleDown(rotate(bmp, orientation(ctx, uri)));

        File dir = new File(ctx.getFilesDir(), DIR);
        if (!dir.isDirectory() && !dir.mkdirs()) return null;
        File out = new File(dir, UUID.randomUUID() + ".jpg");
        try (OutputStream os = new FileOutputStream(out)) {
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, os);
        } catch (IOException e) {
            out.delete();
            return null;
        } finally {
            bmp.recycle();
        }
        return out.getAbsolutePath();
    }

    /** Xoá ảnh cũ khi đổi/bỏ ảnh; chỉ xoá file nằm trong thư mục ảnh sân của app. */
    public static void delete(Context ctx, String path) {
        if (path == null) return;
        File dir = new File(ctx.getFilesDir(), DIR);
        File f = new File(path);
        if (dir.equals(f.getParentFile())) f.delete();
    }

    private static int orientation(Context ctx, Uri uri) {
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return ExifInterface.ORIENTATION_NORMAL;
            return new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException | SecurityException e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private static Bitmap rotate(Bitmap src, int orientation) {
        int deg;
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90: deg = 90; break;
            case ExifInterface.ORIENTATION_ROTATE_180: deg = 180; break;
            case ExifInterface.ORIENTATION_ROTATE_270: deg = 270; break;
            default: return src;
        }
        Matrix m = new Matrix();
        m.postRotate(deg);
        Bitmap out = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
        if (out != src) src.recycle();
        return out;
    }

    private static Bitmap scaleDown(Bitmap src) {
        int max = Math.max(src.getWidth(), src.getHeight());
        if (max <= MAX_SIDE) return src;
        float k = (float) MAX_SIDE / max;
        Bitmap out = Bitmap.createScaledBitmap(src, Math.round(src.getWidth() * k),
                Math.round(src.getHeight() * k), true);
        if (out != src) src.recycle();
        return out;
    }
}
