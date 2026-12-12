package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.UnstableApi
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.model.ClipMediaType
import com.example.data.model.ExportSettings
import com.example.data.model.TextOverlayClip
import com.example.data.repository.ProjectModel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ExportProgressState {
    data object Idle : ExportProgressState
    data class Running(val percent: Int) : ExportProgressState
    data class Completed(
        val filePath: String,
        val fileSizeBytes: Long,
        val galleryUri: Uri?
    ) : ExportProgressState
    data class Failed(val message: String) : ExportProgressState
}

@UnstableApi
object AsyaMediaEngine {

    fun buildComposition(project: ProjectModel): Composition? {
        val mainClips = project.timeline.mainClips
        if (mainClips.isEmpty()) return null

        val editedVideoItems = mainClips.map { clip ->
            val mediaItemBuilder = MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))

            if (clip.mediaType == ClipMediaType.IMAGE) {
                mediaItemBuilder.setImageDurationMs(clip.effectiveDurationMs)
            } else {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 300L))
                        .build()
                )
            }

            val videoEffects = ColorFilterEffectFactory.buildMedia3VideoEffects(
                clip = clip,
                masterGrade = project.timeline.masterColorGrade
            )
            val audioProcessors = mutableListOf<AudioProcessor>()
            if (!clip.isMuted && clip.volume != 1.0f && clip.mediaType == ClipMediaType.VIDEO) {
                val gain = clip.volume.coerceIn(0f, 1.5f)
                val mixer = ChannelMixingAudioProcessor().apply {
                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(gain))
                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(1, 1).scaleBy(gain))
                }
                audioProcessors.add(mixer)
            }

            EditedMediaItem.Builder(mediaItemBuilder.build())
                .apply {
                    if (clip.mediaType == ClipMediaType.IMAGE) {
                        setFrameRate(project.fps)
                    } else {
                        setDurationUs(clip.sourceDurationMs * 1000L)
                        if (clip.isMuted) setRemoveAudio(true)
                    }
                    setEffects(Effects(audioProcessors, videoEffects))
                }
                .build()
        }

        val mainSequence = EditedMediaItemSequence.Builder(editedVideoItems).build()

        val activeAudio = project.timeline.audioClips.filter { !it.isMuted }
        val sequences = mutableListOf(mainSequence)

        if (activeAudio.isNotEmpty()) {
            val audioItems = activeAudio.map { audio ->
                val item = MediaItem.Builder()
                    .setUri(Uri.parse(audio.uriString))
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(audio.trimStartMs)
                            .setEndPositionMs(audio.trimEndMs.coerceAtLeast(audio.trimStartMs + 500L))
                            .build()
                    )
                    .build()
                EditedMediaItem.Builder(item)
                    .setDurationUs(audio.sourceDurationMs * 1000L)
                    .setRemoveVideo(true)
                    .build()
            }
            sequences.add(
                EditedMediaItemSequence.Builder(audioItems)
                    .setIsLooping(false)
                    .build()
            )
        }

        val targetHeight = when (project.resolutionLabel) {
            "4K" -> 2160
            "720p" -> 720
            else -> 1080
        }
        val presentationEffect: Effect = Presentation.createForAspectRatio(
            project.aspectRatio.ratioValue,
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        )
        val sizeEffect: Effect = Presentation.createForShortSide(targetHeight.coerceAtMost(1080))

        val compositionEffects = mutableListOf(presentationEffect, sizeEffect)
        val textOverlays = project.timeline.textOverlays
        if (textOverlays.isNotEmpty()) {
            val overlays = textOverlays.map { item ->
                val bmp = renderTextOverlayBitmap(item)
                val ndcX = (item.xNormalized * 2f - 1f).coerceIn(-0.85f, 0.85f)
                val ndcY = (1f - item.yNormalized * 2f).coerceIn(-0.85f, 0.85f)
                val settings = StaticOverlaySettings.Builder()
                    .setOverlayFrameAnchor(0f, 0f)
                    .setBackgroundFrameAnchor(ndcX, ndcY)
                    .build()
                BitmapOverlay.createStaticBitmapOverlay(bmp, settings)
            }
            compositionEffects.add(OverlayEffect(overlays))
        }

        return Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), compositionEffects))
            .build()
    }

    private fun renderTextOverlayBitmap(item: TextOverlayClip): Bitmap {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.colorHex.toInt()
            textSize = (item.fontSizeSp * 2.2f).coerceIn(32f, 96f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val paddingH = 36f
        val paddingV = 22f
        val textWidth = textPaint.measureText(item.text).coerceAtLeast(120f)
        val fm = textPaint.fontMetrics
        val textHeight = fm.descent - fm.ascent

        val width = (textWidth + paddingH * 2).toInt().coerceIn(160, 1400)
        val height = (textHeight + paddingV * 2).toInt().coerceIn(72, 400)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.backgroundHex.toInt()
        }
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, 20f, 20f, bgPaint)

        val baseline = (height / 2f) - ((fm.ascent + fm.descent) / 2f)
        canvas.drawText(item.text, width / 2f, baseline, textPaint)
        return bitmap
    }

    fun exportProject(
        context: Context,
        project: ProjectModel,
        settings: ExportSettings,
        onTransformerCreated: (Transformer) -> Unit
    ): Flow<ExportProgressState> = callbackFlow {
        val composition = buildComposition(
            project.copy(
                resolutionLabel = settings.resolutionLabel,
                fps = settings.fps
            )
        )
        if (composition == null) {
            trySend(ExportProgressState.Failed("أضف مقطع فيديو أو صورة واحدة على الأقل قبل التصدير."))
            close()
            return@callbackFlow
        }

        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "asya" }
        val outputFile = File(exportDir, "${safeTitle}_$stamp.mp4")

        val mainHandler = Handler(Looper.getMainLooper())
        var isDone = false

        lateinit var transformer: Transformer
        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                isDone = true
                val galleryUri = saveToMediaStore(context, outputFile, "${safeTitle}_$stamp.mp4")
                trySend(
                    ExportProgressState.Completed(
                        filePath = outputFile.absolutePath,
                        fileSizeBytes = outputFile.length(),
                        galleryUri = galleryUri
                    )
                )
                close()
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                isDone = true
                trySend(
                    ExportProgressState.Failed(
                        exportException.localizedMessage ?: "تعذر تصدير الفيديو"
                    )
                )
                close()
            }
        }

        val builder = Transformer.Builder(context)
            .addListener(listener)
        if (settings.useHevc) {
            builder.setVideoMimeType(MimeTypes.VIDEO_H265)
        } else {
            builder.setVideoMimeType(MimeTypes.VIDEO_H264)
        }
        transformer = builder.build()
        onTransformerCreated(transformer)

        trySend(ExportProgressState.Running(0))
        mainHandler.post {
            runCatching {
                transformer.start(composition, outputFile.absolutePath)
            }.onFailure { err ->
                isDone = true
                trySend(ExportProgressState.Failed(err.localizedMessage ?: "فشل بدء التصدير"))
                close()
            }
        }

        val progressHolder = ProgressHolder()
        val poller = object : Runnable {
            override fun run() {
                if (isDone) return
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    trySend(ExportProgressState.Running(progressHolder.progress.coerceIn(0, 99)))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED && !isDone) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        mainHandler.postDelayed(poller, 300L)

        awaitClose {
            isDone = true
            mainHandler.removeCallbacks(poller)
            mainHandler.post {
                runCatching { transformer.cancel() }
            }
        }
    }

    private fun saveToMediaStore(context: Context, sourceFile: File, displayName: String): Uri? {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return null
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_MOVIES}/ASYA Video Editor"
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }

    fun buildShareIntent(context: Context, filePath: String): Intent {
        val file = File(filePath)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
