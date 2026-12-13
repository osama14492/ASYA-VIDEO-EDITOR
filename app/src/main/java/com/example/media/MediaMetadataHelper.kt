package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.DrawableRes
import com.example.data.model.AudioTrackClip
import com.example.data.model.ClipMediaType
import com.example.data.model.OverlayClip
import com.example.data.model.VideoClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object MediaMetadataHelper {

    fun tryTakePersistablePermission(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    suspend fun buildVideoOrImageClip(
        context: Context,
        uri: Uri
    ): VideoClip = withContext(Dispatchers.IO) {
        tryTakePersistablePermission(context, uri)
        val mime = context.contentResolver.getType(uri).orEmpty()
        val displayName = resolveDisplayName(context, uri) ?: "مقطع جديد"
        val isImage = mime.startsWith("image/")

        if (isImage) {
            val thumbPath = saveImageThumbnail(context, uri)
            VideoClip(
                uriString = uri.toString(),
                title = displayName,
                mediaType = ClipMediaType.IMAGE,
                sourceDurationMs = 5000L,
                trimStartMs = 0L,
                trimEndMs = 5000L,
                thumbnailPaths = listOfNotNull(thumbPath)
            )
        } else {
            val retriever = MediaMetadataRetriever()
            var durationMs = 5000L
            val thumbs = mutableListOf<String>()
            try {
                retriever.setDataSource(context, uri)
                val durationStr =
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                durationMs = durationStr?.toLongOrNull()?.coerceAtLeast(1000L) ?: 5000L

                val sampleCount = 5
                val thumbDir = File(context.filesDir, "thumbnails").apply { mkdirs() }
                val clipKey = UUID.randomUUID().toString().take(8)
                for (i in 0 until sampleCount) {
                    val timeUs = ((durationMs * (i + 0.5)) / sampleCount).toLong() * 1000L
                    val frame = retriever.getFrameAtTime(
                        timeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    )
                    if (frame != null) {
                        val scaled = scaleBitmapForThumb(frame, 180)
                        val file = File(thumbDir, "th_${clipKey}_$i.jpg")
                        FileOutputStream(file).use { out ->
                            scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
                        }
                        if (scaled !== frame) scaled.recycle()
                        frame.recycle()
                        thumbs.add(file.absolutePath)
                    }
                }
            } catch (_: Exception) {
                // Fallback gracefully if device codec cannot extract frame
            } finally {
                runCatching { retriever.release() }
            }

            VideoClip(
                uriString = uri.toString(),
                title = displayName,
                mediaType = ClipMediaType.VIDEO,
                sourceDurationMs = durationMs,
                trimStartMs = 0L,
                trimEndMs = durationMs,
                thumbnailPaths = thumbs
            )
        }
    }

    suspend fun buildOverlayClip(
        context: Context,
        uri: Uri,
        startMs: Long
    ): OverlayClip = withContext(Dispatchers.IO) {
        val base = buildVideoOrImageClip(context, uri)
        OverlayClip(
            uriString = base.uriString,
            title = base.title,
            mediaType = base.mediaType,
            startMs = startMs,
            durationMs = base.effectiveDurationMs.coerceIn(1500L, 6000L)
        )
    }

    suspend fun buildAudioTrackClip(
        context: Context,
        uri: Uri,
        startOffsetMs: Long
    ): AudioTrackClip = withContext(Dispatchers.IO) {
        tryTakePersistablePermission(context, uri)
        val displayName = resolveDisplayName(context, uri) ?: "مقطع صوتي"
        var durationMs = 15000L
        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == "file") {
                val path = uri.path ?: throw IllegalArgumentException("مسار الملف الصوتي غير صالح")
                retriever.setDataSource(path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val durationStr =
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durationMs = durationStr?.toLongOrNull()?.coerceAtLeast(1000L) ?: 15000L
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }
        AudioTrackClip(
            uriString = uri.toString(),
            title = displayName,
            startOffsetMs = startOffsetMs,
            sourceDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs
        )
    }

    suspend fun extractFrameBitmap(context: Context, clip: VideoClip, positionMs: Long): Bitmap? =
        withContext(Dispatchers.IO) {
            val uri = Uri.parse(clip.uriString)
            if (clip.mediaType == ClipMediaType.IMAGE) {
                return@withContext runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()?.let { scaleBitmapForThumb(it, 720) }
            }
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val targetUs = positionMs.coerceIn(0L, clip.sourceDurationMs) * 1000L
                val frame = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                frame?.let { scaleBitmapForThumb(it, 720) }
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    fun materializeDrawableToFile(
        context: Context,
        @DrawableRes drawableResId: Int,
        fileName: String
    ): File {
        val dir = File(context.filesDir, "template_media").apply { mkdirs() }
        val target = File(dir, fileName)
        if (!target.exists()) {
            val bmp = BitmapFactory.decodeResource(context.resources, drawableResId)
            FileOutputStream(target).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            bmp.recycle()
        }
        return target
    }

    private fun saveImageThumbnail(context: Context, uri: Uri): String? {
        return runCatching {
            val thumbDir = File(context.filesDir, "thumbnails").apply { mkdirs() }
            val file = File(thumbDir, "img_${UUID.randomUUID().toString().take(8)}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bmp = BitmapFactory.decodeStream(input) ?: return null
                val scaled = scaleBitmapForThumb(bmp, 320)
                FileOutputStream(file).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                if (scaled !== bmp) scaled.recycle()
                bmp.recycle()
            }
            file.absolutePath
        }.getOrNull()
    }

    private fun scaleBitmapForThumb(source: Bitmap, maxWidth: Int): Bitmap {
        if (source.width <= maxWidth) return source
        val ratio = maxWidth.toFloat() / source.width.toFloat()
        val height = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, maxWidth, height, true)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") {
            return uri.lastPathSegment
        }
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
