package app.sbandcode.android.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

/** Shared across composer/history. Cache eviction never recycles a bitmap still drawn by Compose. */
object PhotoThumbnails {
    private val slots = Semaphore(2)
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 32)
        .coerceIn(2L * 1024 * 1024, 8L * 1024 * 1024).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    fun trim() = cache.evictAll()

    suspend fun load(path: String, pixels: Int): Bitmap? = withContext(Dispatchers.IO) {
        val target = pixels.coerceIn(48, 512)
        val file = File(path)
        val key = "$path:${file.lastModified()}:$target"
        cache.get(key)?.let { return@withContext it }
        slots.withPermit {
            coroutineContext.ensureActive()
            cache.get(key)?.let { return@withPermit it }
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withPermit null
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > target * 2) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                })?.also { cache.put(key, it) }
            } catch (_: Exception) { null }
            catch (_: OutOfMemoryError) { trim(); null }
        }
    }
}
