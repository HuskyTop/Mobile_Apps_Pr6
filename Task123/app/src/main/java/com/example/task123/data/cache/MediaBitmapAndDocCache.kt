package com.example.task123.data.cache

import android.graphics.Bitmap
import android.util.LruCache
import java.util.Locale

// Memory-bounded LRU cache for optimized image thumbnails, PDF page bitmaps, and parsed DOCX text
class MediaBitmapAndDocCache {

    // Allocate up to 1/8th of available VM memory for decoded Bitmaps
    private val maxBitmapMemoryKb: Int =
        ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceAtLeast(8 * 1024)

    private val bitmapCache = object : LruCache<String, Bitmap>(maxBitmapMemoryKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return (bitmap.byteCount / 1024).coerceAtLeast(1)
        }
    }

    private val docxTextCache = LruCache<String, String>(40)

    fun getBitmap(key: String): Bitmap? = bitmapCache.get(key)

    fun putBitmap(key: String, bitmap: Bitmap) {
        if (bitmapCache.get(key) == null) {
            bitmapCache.put(key, bitmap)
        }
    }

    fun getDocxText(key: String): String? = docxTextCache.get(key)

    fun putDocxText(key: String, text: String) {
        docxTextCache.put(key, text)
    }

    // Evicts all cached thumbnails, preview bitmaps, and text entries for a removed/updated item
    fun evictItem(itemId: String) {
        val snapshotKeys = bitmapCache.snapshot().keys
        snapshotKeys.filter { it.startsWith(itemId) }.forEach { bitmapCache.remove(it) }
        docxTextCache.remove(itemId)
    }

    fun getCacheStatsSummary(): String {
        val usedMb = bitmapCache.size() / 1024.0
        val maxMb = maxBitmapMemoryKb / 1024.0
        val hits = bitmapCache.hitCount()
        val misses = bitmapCache.missCount()
        return String.format(
            Locale.US,
            "LRU-кеш: %.1f / %.0f МБ • Влучань: %d (промахів: %d)",
            usedMb,
            maxMb,
            hits,
            misses
        )
    }
}