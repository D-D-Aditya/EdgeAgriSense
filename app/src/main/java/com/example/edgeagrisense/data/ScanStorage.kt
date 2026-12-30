package com.example.edgeagrisense.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

/**
 * Stores, pre-decodes, caches (as Compose ImageBitmap), and cleans up 1:1 scan thumbnails
 * so LazyColumn scrolling hits memory directly without main-thread decoding or wrapper churn.
 */
object ScanStorage {
    private const val DIR_NAME = "scan_history"
    private const val MAX_CACHE_BYTES = 12 * 1024 * 1024

    private data class CachedEntry(val imageBitmap: ImageBitmap, val bytes: Int)

    private val thumbnailCache = object : LruCache<String, CachedEntry>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: CachedEntry): Int = value.bytes
    }

    private fun cacheKey(path: String, targetPx: Int): String = "$path@$targetPx"

    fun getCachedThumbnail(path: String?, targetPx: Int = 160): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return thumbnailCache.get(cacheKey(path, targetPx))?.imageBitmap
    }

    suspend fun saveCropThumbnail(context: Context, squareBitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        val thumbSize = 512
        val scaled = if (squareBitmap.width != thumbSize || squareBitmap.height != thumbSize) {
            Bitmap.createScaledBitmap(squareBitmap, thumbSize, thumbSize, true)
        } else {
            squareBitmap
        }
        try {
            file.outputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        } finally {
            if (scaled !== squareBitmap) scaled.recycle()
        }
        file.absolutePath
    }

    suspend fun loadThumbnailAsync(path: String?, targetPx: Int = 160): ImageBitmap? = withContext(Dispatchers.IO) {
        decodeIntoCache(path, targetPx)
    }

    /** Pre-warms upcoming off-screen thumbnails in Dispatchers.IO ahead of scroll. */
    suspend fun prefetchThumbnails(paths: List<String?>, targetPx: Int = 160) = withContext(Dispatchers.IO) {
        for (path in paths) {
            if (!path.isNullOrBlank() && getCachedThumbnail(path, targetPx) == null) {
                decodeIntoCache(path, targetPx)
            }
        }
    }

    private fun decodeIntoCache(path: String?, targetPx: Int): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        getCachedThumbnail(path, targetPx)?.let { return it }

        val file = File(path)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        while (maxSide / (sampleSize * 2) >= targetPx) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        val imageBitmap = decoded.asImageBitmap()
        thumbnailCache.put(cacheKey(path, targetPx), CachedEntry(imageBitmap, decoded.byteCount))
        return imageBitmap
    }

    fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    suspend fun deleteFile(path: String?) = withContext(Dispatchers.IO) {
        if (!path.isNullOrBlank()) {
            thumbnailCache.remove(cacheKey(path, 160))
            File(path).delete()
        }
    }

    suspend fun clearAllFiles(context: Context) = withContext(Dispatchers.IO) {
        thumbnailCache.evictAll()
        File(context.filesDir, DIR_NAME).deleteRecursively()
    }
}
