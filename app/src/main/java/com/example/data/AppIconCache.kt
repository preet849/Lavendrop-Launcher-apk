package com.example.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Memory-bounded icon cache that rasterizes app icons off the main thread at exact display size,
 * keeping scroll and paging smooth on low-end devices.
 */
class AppIconCache(private val context: Context) {

    private val targetIconPx: Int = (56f * context.resources.displayMetrics.density)
        .roundToInt()
        .coerceIn(96, 192)

    private val cache: LruCache<String, ImageBitmap> = object : LruCache<String, ImageBitmap>(180) {}

    fun getCached(componentKey: String): ImageBitmap? = cache.get(componentKey)

    suspend fun loadIcon(packageName: String, className: String): ImageBitmap? {
        val key = "$packageName/$className"
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            cache.get(key)?.let { return@withContext it }
            val drawable = runCatching {
                context.packageManager.getActivityIcon(ComponentName(packageName, className))
            }.getOrElse {
                runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
            } ?: return@withContext null

            val bitmap = Bitmap.createBitmap(targetIconPx, targetIconPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, targetIconPx, targetIconPx)
            drawable.draw(canvas)

            val imageBitmap = bitmap.asImageBitmap()
            cache.put(key, imageBitmap)
            imageBitmap
        }
    }

    fun evictPackage(packageName: String) {
        val prefix = "$packageName/"
        cache.snapshot().keys
            .filter { it.startsWith(prefix) }
            .forEach { cache.remove(it) }
    }

    fun clear() {
        cache.evictAll()
    }
}
