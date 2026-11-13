package app.relay.chat.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;
import app.relay.chat.engine.Async;

/** Async, cached thumbnail loading for attachment previews. */
public final class Thumbs {
    private Thumbs() {}

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap b) {
            return b.getByteCount();
        }
    };

    public static void load(final ImageView iv, final String path, final int maxPx) {
        final String key = path + "@" + maxPx;
        iv.setTag(key);
        Bitmap hit = CACHE.get(key);
        if (hit != null) {
            iv.setImageBitmap(hit);
            return;
        }
        iv.setImageDrawable(null);
        Async.io(() -> {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= maxPx) sample *= 2;
            BitmapFactory.Options d = new BitmapFactory.Options();
            d.inSampleSize = sample;
            final Bitmap b = BitmapFactory.decodeFile(path, d);
            if (b == null) return;
            CACHE.put(key, b);
            Async.main(() -> {
                if (key.equals(iv.getTag())) iv.setImageBitmap(b);
            });
        });
    }
}
