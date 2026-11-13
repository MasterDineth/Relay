package app.relay.chat.engine;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;
import app.relay.chat.data.Att;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Photo import: decode safely, fix rotation, downscale, store as JPEG; and turn stored photos into data URLs. */
final class ImageUtil {
    private ImageUtil() {}

    private static final int MAX_SIDE = 1600;

    static Att importImage(Context ctx, Uri uri, File dir, String displayName) throws IOException {
        ContentResolver cr = ctx.getContentResolver();
        Bitmap bmp = decode(cr, uri);
        if (bmp == null) throw new IOException("Couldn't read that image.");
        int orientation = exifOrientation(cr, uri);
        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                m.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                m.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                m.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                m.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                m.postScale(1, -1);
                break;
            default:
                break;
        }
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        float scale = Math.min(1f, (float) MAX_SIDE / Math.max(w, h));
        if (scale < 1f) m.postScale(scale, scale);
        Bitmap out = bmp;
        if (!m.isIdentity()) {
            out = Bitmap.createBitmap(bmp, 0, 0, w, h, m, true);
            if (out != bmp) bmp.recycle();
        }
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        String base = "IMG_" + System.currentTimeMillis();
        File f = new File(dir, base + ".jpg");
        try (FileOutputStream fos = new FileOutputStream(f)) {
            out.compress(Bitmap.CompressFormat.JPEG, 85, fos);
        }
        Att a = new Att();
        a.kind = Att.IMAGE;
        a.name = displayName == null || displayName.isEmpty() ? f.getName() : displayName;
        a.path = f.getAbsolutePath();
        a.mime = "image/jpeg";
        a.size = f.length();
        a.summary = out.getWidth() + "\u00D7" + out.getHeight();
        out.recycle();
        return a;
    }

    private static Bitmap decode(ContentResolver cr, Uri uri) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                return ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, uri), new ImageDecoder.OnHeaderDecodedListener() {
                    @Override
                    public void onHeaderDecoded(ImageDecoder decoder, ImageDecoder.ImageInfo info, ImageDecoder.Source source) {
                        int max = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                        if (max > MAX_SIDE) {
                            float s = (float) MAX_SIDE / max;
                            decoder.setTargetSize(Math.round(info.getSize().getWidth() * s), Math.round(info.getSize().getHeight() * s));
                        }
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    }
                });
            } catch (IOException | RuntimeException e) {
                // fall through to the classic decoder
            }
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = cr.openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        int max = Math.max(bounds.outWidth, bounds.outHeight);
        while (max / sample > MAX_SIDE * 2) sample *= 2;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        try (InputStream in = cr.openInputStream(uri)) {
            return in == null ? null : BitmapFactory.decodeStream(in, null, o);
        }
    }

    private static int exifOrientation(ContentResolver cr, Uri uri) {
        try (InputStream in = cr.openInputStream(uri)) {
            if (in == null) return ExifInterface.ORIENTATION_NORMAL;
            return new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException | RuntimeException e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    static String dataUrl(Att a) throws IOException {
        try (FileInputStream in = new FileInputStream(a.path)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return "data:image/jpeg;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
        }
    }
}
