package app.relay.chat.ui.composer

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-memory LRU cache and async Compose loader for local attachment image previews.
 * Decodes thumbnails off the main thread with subsampling so the Carousel stays silky smooth.
 */
internal object AttachmentThumbnailCache {
    private val cache = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 4).coerceAtLeast(1)
        }
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun decodeSampled(path: String, maxPx: Int): ImageBitmap? {
        if (path.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null

        var sample = 1
        while (longest / (sample * 2) >= maxPx) {
            sample *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeFile(path, decodeOptions) ?: return null
        return bmp.asImageBitmap()
    }
}

@Composable
internal fun rememberAttachmentThumbnail(
    path: String,
    maxPx: Int = 360
): State<ImageBitmap?> {
    val cacheKey = "$path@$maxPx"
    val initial = AttachmentThumbnailCache.get(cacheKey)
    return produceState(initialValue = initial, key1 = path, key2 = maxPx) {
        if (path.isEmpty()) {
            value = null
            return@produceState
        }
        val hit = AttachmentThumbnailCache.get(cacheKey)
        if (hit != null) {
            value = hit
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            AttachmentThumbnailCache.decodeSampled(path, maxPx)
        }
        if (decoded != null) {
            AttachmentThumbnailCache.put(cacheKey, decoded)
            value = decoded
        }
    }
}
