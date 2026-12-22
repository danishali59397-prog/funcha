package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

/**
 * Storage-light Sticker & Meme engine designed for 4GB RAM / 64GB storage devices:
 * - Downsamples picked images with inJustDecodeBounds / inSampleSize BEFORE decoding.
 * - Caps dimensions to max 512x512 and compresses to WebP/JPEG (~100–140 KB max).
 * - Keeps a strictly bounded in-memory LruCache (max ~4 MB) so RAM never spikes.
 */
object StickerManager {
    private const val MAX_DIM = 512
    private const val MAX_BYTES = 140 * 1024
    private const val MAX_SAVED_STICKERS = 24
    private const val STICKERS_DIR = "my_stickers"
    private const val INDEX_FILE = "index.json"

    data class SavedSticker(
        val id: String,
        val fileName: String,
        val caption: String,
        val createdAt: Long
    )

    // Strictly bounded ~4 MB LRU cache for sticker bitmaps
    private val bitmapCache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun loadSavedStickers(context: Context): List<SavedSticker> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, STICKERS_DIR)
            val idx = File(dir, INDEX_FILE)
            if (!idx.exists()) return@withContext emptyList()
            val arr = JSONArray(idx.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val fn = o.optString("file", "")
                    if (fn.isNotBlank() && File(dir, fn).exists()) {
                        add(
                            SavedSticker(
                                id = o.optString("id", fn),
                                fileName = fn,
                                caption = o.optString("cap", ""),
                                createdAt = o.optLong("ts", 0L)
                            )
                        )
                    }
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    suspend fun loadStickerBase64(context: Context, sticker: SavedSticker): String? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(File(context.filesDir, STICKERS_DIR), sticker.fileName)
            if (!file.exists()) return@withContext null
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    suspend fun decodeCachedBitmapFromBase64(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = "b64_${base64.hashCode()}_${base64.length}"
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        return withContext(Dispatchers.Default) {
            runCatching {
                val bytes = Base64.decode(base64, Base64.NO_WRAP)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM, MAX_DIM)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.also { bmp ->
                    bitmapCache.put(key, bmp)
                }
            }.getOrNull()
        }
    }

    suspend fun decodeCachedBitmapFromFile(context: Context, sticker: SavedSticker): Bitmap? {
        val key = "file_${sticker.id}"
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val file = File(File(context.filesDir, STICKERS_DIR), sticker.fileName)
                if (!file.exists()) return@withContext null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 256, 256)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.also { bmp ->
                    bitmapCache.put(key, bmp)
                }
            }.getOrNull()
        }
    }

    suspend fun createMemeStickerFromUri(
        context: Context,
        uri: Uri,
        topText: String,
        bottomText: String,
        textColorHex: Int,
        outlineEnabled: Boolean
    ): Result<Pair<SavedSticker, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = decodeDownsampledUri(context, uri, MAX_DIM)
                ?: error("Could not read selected image.")
            val composed = renderMemeOverlay(base, topText, bottomText, textColorHex, outlineEnabled)
            if (base != composed) base.recycle()
            val bytes = compressToTarget(composed)
            composed.recycle()
            saveStickerBytes(context, bytes, caption = topText.ifBlank { bottomText }.take(36))
        }
    }

    suspend fun createMemeStickerFromGradient(
        context: Context,
        gradientStartHex: Int,
        gradientEndHex: Int,
        centerEmoji: String,
        topText: String,
        bottomText: String,
        textColorHex: Int,
        outlineEnabled: Boolean
    ): Result<Pair<SavedSticker, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = Bitmap.createBitmap(MAX_DIM, MAX_DIM, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, MAX_DIM.toFloat(), MAX_DIM.toFloat(),
                    gradientStartHex, gradientEndHex, Shader.TileMode.CLAMP
                )
            }
            val rect = RectF(0f, 0f, MAX_DIM.toFloat(), MAX_DIM.toFloat())
            canvas.drawRoundRect(rect, 68f, 68f, bgPaint)

            // Soft subtle inner ring
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = Color.argb(65, 255, 255, 255)
            }
            canvas.drawRoundRect(RectF(14f, 14f, MAX_DIM - 14f, MAX_DIM - 14f), 58f, 58f, ringPaint)

            if (centerEmoji.isNotBlank()) {
                val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = Paint.Align.CENTER
                    textSize = 188f
                }
                val fm = emojiPaint.fontMetrics
                val cy = MAX_DIM / 2f - (fm.ascent + fm.descent) / 2f
                canvas.drawText(centerEmoji, MAX_DIM / 2f, cy, emojiPaint)
            }

            val composed = renderMemeOverlay(bmp, topText, bottomText, textColorHex, outlineEnabled)
            if (bmp != composed) bmp.recycle()
            val bytes = compressToTarget(composed)
            composed.recycle()
            saveStickerBytes(context, bytes, caption = topText.ifBlank { bottomText }.ifBlank { centerEmoji }.take(36))
        }
    }

    suspend fun deleteSticker(context: Context, stickerId: String) = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, STICKERS_DIR)
            val current = loadSavedStickers(context).toMutableList()
            val target = current.firstOrNull { it.id == stickerId }
            if (target != null) {
                File(dir, target.fileName).delete()
                bitmapCache.remove("file_${target.id}")
                current.removeAll { it.id == stickerId }
                writeIndex(dir, current)
            }
        }
    }

    fun pruneStaleTempCache(context: Context) {
        runCatching {
            val cutoff = System.currentTimeMillis() - 6L * 60L * 60L * 1000L
            listOf("voice_play", "voice_notes", "image_cache").forEach { sub ->
                val dir = File(context.cacheDir, sub)
                if (!dir.exists()) return@forEach
                dir.listFiles()?.forEach { f ->
                    if (f.lastModified() < cutoff || sub.startsWith("voice_")) {
                        runCatching { f.deleteRecursively() }
                    }
                }
            }
        }
    }

    private fun saveStickerBytes(context: Context, bytes: ByteArray, caption: String): Pair<SavedSticker, String> {
        val dir = File(context.filesDir, STICKERS_DIR).apply { mkdirs() }
        val id = "stk_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val ext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "webp" else "jpg"
        val fileName = "$id.$ext"
        File(dir, fileName).writeBytes(bytes)

        val current = runCatching {
            val idx = File(dir, INDEX_FILE)
            if (!idx.exists()) mutableListOf() else {
                val arr = JSONArray(idx.readText())
                MutableList(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    SavedSticker(o.optString("id"), o.optString("file"), o.optString("cap"), o.optLong("ts"))
                }
            }
        }.getOrDefault(mutableListOf())

        val entry = SavedSticker(id, fileName, caption, System.currentTimeMillis())
        current.add(0, entry)
        while (current.size > MAX_SAVED_STICKERS) {
            val removed = current.removeAt(current.lastIndex)
            runCatching { File(dir, removed.fileName).delete() }
            bitmapCache.remove("file_${removed.id}")
        }
        writeIndex(dir, current)
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return entry to b64
    }

    private fun writeIndex(dir: File, list: List<SavedSticker>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("file", s.fileName)
                put("cap", s.caption)
                put("ts", s.createdAt)
            })
        }
        File(dir, INDEX_FILE).writeText(arr.toString())
    }

    private fun decodeDownsampledUri(context: Context, uri: Uri, reqSize: Int): Bitmap? {
        val cr = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqSize, reqSize)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) } ?: return null
        val maxSide = maxOf(raw.width, raw.height)
        if (maxSide <= reqSize) return raw
        val scale = reqSize.toFloat() / maxSide.toFloat()
        val dstW = (raw.width * scale).toInt().coerceAtLeast(1)
        val dstH = (raw.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(raw, dstW, dstH, true)
        if (scaled != raw) raw.recycle()
        return scaled
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun renderMemeOverlay(
        src: Bitmap,
        topText: String,
        bottomText: String,
        textColorHex: Int,
        outlineEnabled: Boolean
    ): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val textSize = (minOf(w, h) * 0.115f).coerceIn(28f, 62f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorHex
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val strokePaint = Paint(fillPaint).apply {
            style = Paint.Style.STROKE
            strokeWidth = (textSize * 0.16f).coerceAtLeast(5f)
            strokeJoin = Paint.Join.ROUND
            color = Color.BLACK
        }

        val cleanTop = topText.trim().uppercase()
        if (cleanTop.isNotEmpty()) {
            drawCenteredMemeText(canvas, cleanTop, w / 2f, textSize + 22f, w * 0.9f, fillPaint, strokePaint, outlineEnabled)
        }
        val cleanBottom = bottomText.trim().uppercase()
        if (cleanBottom.isNotEmpty()) {
            drawCenteredMemeText(canvas, cleanBottom, w / 2f, h - 28f, w * 0.9f, fillPaint, strokePaint, outlineEnabled)
        }
        return out
    }

    private fun drawCenteredMemeText(
        canvas: Canvas,
        text: String,
        cx: Float,
        baselineY: Float,
        maxWidth: Float,
        fill: Paint,
        stroke: Paint,
        outline: Boolean
    ) {
        val rect = Rect()
        var currentSize = fill.textSize
        fill.getTextBounds(text, 0, text.length, rect)
        while (rect.width() > maxWidth && currentSize > 20f) {
            currentSize -= 3f
            fill.textSize = currentSize
            stroke.textSize = currentSize
            fill.getTextBounds(text, 0, text.length, rect)
        }
        if (outline) canvas.drawText(text, cx, baselineY, stroke)
        canvas.drawText(text, cx, baselineY, fill)
    }

    private fun compressToTarget(bitmap: Bitmap): ByteArray {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.JPEG
        }
        var quality = 82
        var bytes: ByteArray
        val out = ByteArrayOutputStream()
        do {
            out.reset()
            bitmap.compress(format, quality, out)
            bytes = out.toByteArray()
            quality -= 10
        } while (bytes.size > MAX_BYTES && quality >= 30)
        return bytes
    }
}
