package com.example.as4.photo

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import java.io.IOException
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 图片目标解码尺寸（像素）。
 */
data class PixelSize(val width: Int, val height: Int)

/**
 * 通过 ContentResolver 查询到的媒体 URI 基础信息。
 */
data class ImageMetadata(
    val displayName: String?,
    val mimeType: String?,
    val sizeBytes: Long?
) {
    fun toSummaryLine(): String {
        val parts = buildList {
            displayName?.takeIf { it.isNotBlank() }?.let(::add)
            mimeType?.takeIf { it.isNotBlank() }?.let(::add)
            sizeBytes?.takeIf { it >= 0L }?.let { add(ImageUriLoader.formatFileSize(it)) }
        }
        return parts.joinToString(" · ")
    }
}

/**
 * 基于 ContentResolver 安全加载 Photo Picker 返回的图片 URI，
 * 避免超高分辨率图片直接加载导致 OOM 或 Canvas 位图超限。
 */
object ImageUriLoader {

    const val DEFAULT_MAX_DIMENSION_PX = 2048

    /**
     * 按长边上限等比例计算目标像素尺寸（适用于 API 28+ ImageDecoder）。
     */
    fun calculateTargetSize(width: Int, height: Int, maxDimension: Int): PixelSize {
        require(maxDimension > 0) { "maxDimension must be positive" }
        if (width <= 0 || height <= 0) {
            return PixelSize(maxDimension, maxDimension)
        }
        val longest = max(width, height)
        if (longest <= maxDimension) {
            return PixelSize(width, height)
        }
        val scale = maxDimension.toDouble() / longest.toDouble()
        return PixelSize(
            width = max(1, (width * scale).roundToInt()),
            height = max(1, (height * scale).roundToInt())
        )
    }

    /**
     * 计算 2 的幂次采样率（适用于 API 24-27 BitmapFactory）。
     */
    fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        require(maxDimension > 0) { "maxDimension must be positive" }
        if (width <= 0 || height <= 0) return 1
        var sampleSize = 1
        var currentWidth = width
        var currentHeight = height
        while (currentWidth > maxDimension || currentHeight > maxDimension) {
            sampleSize *= 2
            currentWidth /= 2
            currentHeight /= 2
        }
        return sampleSize
    }

    /**
     * 将字节数格式化为易读的文件大小字符串。
     */
    fun formatFileSize(bytes: Long): String {
        if (bytes < 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    /**
     * 安全解码指定 URI 指向的图片。失败时返回 null 而非崩溃。
     */
    fun decodeBitmap(
        contentResolver: ContentResolver,
        uri: Uri,
        maxDimension: Int = DEFAULT_MAX_DIMENSION_PX
    ): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val target = calculateTargetSize(
                        width = info.size.width,
                        height = info.size.height,
                        maxDimension = maxDimension
                    )
                    if (target.width != info.size.width || target.height != info.size.height) {
                        decoder.setTargetSize(target.width, target.height)
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                decodeLegacyBitmap(contentResolver, uri, maxDimension)
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun decodeLegacyBitmap(
        contentResolver: ContentResolver,
        uri: Uri,
        maxDimension: Int
    ): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: return null

        val sampleSize = calculateInSampleSize(
            width = boundsOptions.outWidth,
            height = boundsOptions.outHeight,
            maxDimension = maxDimension
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    }

    /**
     * 查询 URI 的展示文件名、MIME 类型与大小，不依赖外部存储权限。
     */
    fun queryMetadata(contentResolver: ContentResolver, uri: Uri): ImageMetadata {
        val mimeType = try {
            contentResolver.getType(uri)
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

        var displayName: String? = null
        var sizeBytes: Long? = null
        try {
            val projection = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                        displayName = cursor.getString(nameIndex)
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        sizeBytes = cursor.getLong(sizeIndex)
                    }
                }
            }
        } catch (_: SecurityException) {
            // 临时 URI 权限不可用时静默降级，仅展示 URI 文本
        } catch (_: IllegalArgumentException) {
            // 部分非标准 Provider 不支持 OpenableColumns 查询
        }

        return ImageMetadata(
            displayName = displayName,
            mimeType = mimeType,
            sizeBytes = sizeBytes
        )
    }
}
