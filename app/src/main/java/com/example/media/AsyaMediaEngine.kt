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
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.OverlaySettings
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.DefaultGainProvider
import androidx.media3.common.audio.GainProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.TimestampWrapper
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.util.Size
import com.example.data.model.ClipMediaType
import com.example.data.model.ExportSettings
import com.example.data.model.OverlayClip
import com.example.data.model.VideoCompositionLayout
import com.example.core.VideoLayoutMath
import com.example.core.OverlayKeyframeMath
import com.example.data.model.StickerOverlayClip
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
private class PipVideoCompositorSettings(
    private val pipClips: List<OverlayClip>,
    private val layout: VideoCompositionLayout
) : VideoCompositorSettings {
    override fun getOutputSize(inputSizes: MutableList<Size>): Size {
        return inputSizes.firstOrNull() ?: Size(1080, 1920)
    }

    override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings {
        if (layout != VideoCompositionLayout.FREE) {
            val cell = VideoLayoutMath.cell(layout, inputId, pipClips.size + 1)
            return StaticOverlaySettings.Builder()
                .setOverlayFrameAnchor(0f, 0f)
                .setBackgroundFrameAnchor(cell.xNormalized * 2f - 1f, 1f - cell.yNormalized * 2f)
                .setScale(cell.scale, cell.scale)
                .setAlphaScale(1f)
                .build()
        }
        if (inputId == 0) return StaticOverlaySettings.Builder().build()
        val pip = pipClips.getOrNull(inputId - 1)
            ?: return StaticOverlaySettings.Builder().build()
        val transform = OverlayKeyframeMath.evaluate(pip, (presentationTimeUs / 1000L - pip.startMs).coerceAtLeast(0L))
        val x = (transform.xNormalized * 2f - 1f).coerceIn(-0.9f, 0.9f)
        val y = (1f - transform.yNormalized * 2f).coerceIn(-0.9f, 0.9f)
        val scale = transform.scale.coerceIn(0.08f, 0.8f)
        return StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(0f, 0f)
            .setBackgroundFrameAnchor(x, y)
            .setScale(scale, scale)
            .setAlphaScale(transform.opacity.coerceIn(0f, 1f))
            .build()
    }
}

@UnstableApi
object AsyaMediaEngine {

    fun buildComposition(context: Context, project: ProjectModel): Composition? {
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
            ).toMutableList()
            addClipTransitionEffect(videoEffects, clip)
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
                    setFrameRate(project.fps)
                    if (clip.mediaType == ClipMediaType.VIDEO) {
                        setDurationUs(clip.trimmedSourceMs * 1000L)
                        if (clip.isMuted) setRemoveAudio(true)
                        if (clip.speed != 1.0f) {
                            val clipSpeed = clip.speed.coerceIn(0.25f, 4.0f)
                            setSpeed(object : SpeedProvider {
                                override fun getSpeed(timeUs: Long): Float = clipSpeed
                                override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
                            })
                        }
                    }
                    setEffects(Effects(audioProcessors, videoEffects))
                }
                .build()
        }

        val mainSequence = EditedMediaItemSequence.Builder(editedVideoItems).build()

        val sequences = mutableListOf(mainSequence)

        // Video PIP uses a parallel video-only sequence. Media3's compositor positions
        // each sequence independently while keeping the main V1 sequence as the background.
        val videoPipClips = project.timeline.overlayClips
            .filter { it.mediaType == ClipMediaType.VIDEO }
        videoPipClips.forEach { pip ->
            val pipMediaItem = MediaItem.Builder()
                .setUri(Uri.parse(pip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(pip.durationMs.coerceAtLeast(300L))
                        .build()
                )
                .build()
            val pipEditedItem = EditedMediaItem.Builder(pipMediaItem)
                .setFrameRate(project.fps)
                .setRemoveAudio(true)
                .build()
            val pipSequence = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_VIDEO))
                .apply {
                    if (pip.startMs > 0L) addGap(pip.startMs)
                    addItem(pipEditedItem)
                }
                .build()
            sequences.add(pipSequence)
        }

        // Every A1 clip is its own parallel audio sequence so its timeline offset is preserved.
        project.timeline.audioClips.filter { !it.isMuted }.forEach { audio ->
            val item = MediaItem.Builder()
                .setUri(Uri.parse(audio.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(audio.trimStartMs)
                        .setEndPositionMs(audio.trimEndMs.coerceAtLeast(audio.trimStartMs + 500L))
                        .build()
                )
                .build()
            val audioDurationMs = audio.effectiveDurationMs
            val gainProvider = DefaultGainProvider.Builder(audio.volume.coerceIn(0f, 1f)).apply {
                val fadeIn = audio.fadeInMs.coerceIn(0L, audioDurationMs)
                val fadeOut = audio.fadeOutMs.coerceIn(0L, audioDurationMs)
                if (fadeIn > 0L) {
                    addFadeAt(0L, fadeIn * 1000L, DefaultGainProvider.FADE_IN_LINEAR)
                }
                if (fadeOut > 0L) {
                    addFadeAt(
                        (audioDurationMs - fadeOut) * 1000L,
                        fadeOut * 1000L,
                        DefaultGainProvider.FADE_OUT_LINEAR
                    )
                }
            }.build()
            val audioProcessors = listOf(GainProcessor(gainProvider))
            val editedAudio = EditedMediaItem.Builder(item)
                .setDurationUs(audio.effectiveDurationMs * 1000L)
                .setRemoveVideo(true)
                .setEffects(Effects(audioProcessors, emptyList()))
                .build()
            val audioSequence = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
                .apply {
                    // Media3 1.11 requires an explicit audio track when an initial gap is present.
                    experimentalSetForceAudioTrack(true)
                    if (audio.startOffsetMs > 0L) addGap(audio.startOffsetMs)
                    addItem(editedAudio)
                }
                .build()
            sequences.add(audioSequence)
        }

        // Media3 sizes output by its short side, preserving the selected project aspect ratio.
        // This produces 2560x1440 for landscape 2K and 1440x2560 for portrait 2K.
        val targetHeight = when (project.resolutionLabel) {
            "4K" -> 2160
            "2K" -> 1440
            "720p" -> 720
            else -> 1080
        }
        val presentationEffect: Effect = Presentation.createForAspectRatio(
            project.aspectRatio.ratioValue,
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        )
        val sizeEffect: Effect = Presentation.createForShortSide(targetHeight)

        val compositionEffects = mutableListOf(presentationEffect, sizeEffect)
        val overlays = mutableListOf<TextureOverlay>()

        project.timeline.textOverlays.forEach { item ->
            overlays += TimedBitmapOverlay(
                bitmap = renderTextOverlayBitmap(item),
                startMs = item.startMs,
                endMs = item.endMs,
                settings = createOverlaySettings(item.xNormalized, item.yNormalized, 1f, 1f)
            )
        }

        // Export still-image PIP layers. Video-in-video layers need a separate multi-video compositor.
        project.timeline.overlayClips
            .filter { it.mediaType == ClipMediaType.IMAGE }
            .forEach { item ->
                val bitmap = decodeOverlayBitmap(context, item.uriString) ?: return@forEach
                overlays += TimedBitmapOverlay(
                    bitmap = bitmap,
                    startMs = item.startMs,
                    endMs = item.endMs,
                    settings = createOverlaySettings(item.xNormalized, item.yNormalized, item.scale, item.opacity),
                    animatedOverlay = item
                )
            }

        project.timeline.stickerOverlays.forEach { item ->
            overlays += TimedBitmapOverlay(
                bitmap = renderStickerOverlayBitmap(item),
                startMs = item.startMs,
                endMs = item.endMs,
                settings = createOverlaySettings(
                    item.xNormalized,
                    item.yNormalized,
                    item.scale.coerceIn(0.2f, 1.5f),
                    1f
                )
            )
        }

        if (overlays.isNotEmpty()) compositionEffects.add(OverlayEffect(overlays))

        val compositionBuilder = Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), compositionEffects))
        if (videoPipClips.isNotEmpty()) {
            compositionBuilder.setVideoCompositorSettings(
                PipVideoCompositorSettings(videoPipClips, project.timeline.videoCompositionLayout)
            )
        }
        return compositionBuilder.build()
    }

    private fun addClipTransitionEffect(effects: MutableList<Effect>, clip: com.example.data.model.VideoClip) {
        val clipDurationUs = (clip.effectiveDurationMs * 1000L).coerceAtLeast(1L)
        val transitionDurationUs = minOf(450_000L, clipDurationUs)
        val transitionStartUs = (clipDurationUs - transitionDurationUs).coerceAtLeast(0L)

        when (clip.transitionOut) {
            com.example.data.model.TransitionType.SLIDE_LEFT -> {
                effects += MatrixTransformation { presentationTimeUs ->
                    val progress = ((presentationTimeUs - transitionStartUs).toFloat() /
                        transitionDurationUs.toFloat()).coerceIn(0f, 1f)
                    Matrix().apply {
                        postTranslate(-0.32f * progress, 0f)
                    }
                }
            }
            com.example.data.model.TransitionType.ZOOM_IN -> {
                effects += MatrixTransformation { presentationTimeUs ->
                    val progress = ((presentationTimeUs - transitionStartUs).toFloat() /
                        transitionDurationUs.toFloat()).coerceIn(0f, 1f)
                    val scale = 1f + 0.18f * progress
                    Matrix().apply {
                        postScale(scale, scale, 0f, 0f)
                    }
                }
            }
            com.example.data.model.TransitionType.FLASH_WHITE -> {
                val flashDurationUs = minOf(120_000L, clipDurationUs)
                effects += TimestampWrapper(
                    Brightness(1f),
                    (clipDurationUs - flashDurationUs).coerceAtLeast(0L),
                    clipDurationUs
                )
            }
            // Media3 Composition does not currently support crossfading video tracks.
            com.example.data.model.TransitionType.NONE,
            com.example.data.model.TransitionType.CROSS_FADE -> Unit
        }
    }

    private fun createOverlaySettings(
        xNormalized: Float,
        yNormalized: Float,
        scale: Float,
        opacity: Float
    ): StaticOverlaySettings {
        val ndcX = (xNormalized * 2f - 1f).coerceIn(-0.9f, 0.9f)
        val ndcY = (1f - yNormalized * 2f).coerceIn(-0.9f, 0.9f)
        val safeScale = scale.coerceIn(0.08f, 1.5f)
        return StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(0f, 0f)
            .setBackgroundFrameAnchor(ndcX, ndcY)
            .setScale(safeScale, safeScale)
            .setAlphaScale(opacity.coerceIn(0f, 1f))
            .build()
    }

    private fun decodeOverlayBitmap(context: Context, uriString: String): Bitmap? =
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
                BitmapFactory.decodeStream(input)
            }
        }.getOrNull()?.let { source ->
            val maxSide = 1200
            val largest = maxOf(source.width, source.height)
            if (largest <= maxSide) source
            else {
                val ratio = maxSide.toFloat() / largest.toFloat()
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * ratio).toInt().coerceAtLeast(1),
                    (source.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== source) source.recycle() }
            }
        }

    private fun renderStickerOverlayBitmap(item: StickerOverlayClip): Bitmap {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val label = item.label.ifBlank { item.iconKey }
        val width = (paint.measureText(label) + 64f).toInt().coerceIn(180, 1100)
        val height = 112
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 12, 18, 30) }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 28f, 28f, background)
        val baseline = (height / 2f) - ((paint.fontMetrics.ascent + paint.fontMetrics.descent) / 2f)
        canvas.drawText(label, width / 2f, baseline, paint)
        return bitmap
    }

    private class TimedBitmapOverlay(
        private val bitmap: Bitmap,
        private val startMs: Long,
        private val endMs: Long,
        private val settings: StaticOverlaySettings,
        private val animatedOverlay: OverlayClip? = null
    ) : BitmapOverlay() {
        private val hiddenBitmap = Bitmap.createBitmap(
            bitmap.width.coerceAtLeast(1),
            bitmap.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            val timeMs = presentationTimeUs / 1000L
            return if (timeMs >= startMs && timeMs < endMs) bitmap else hiddenBitmap
        }

        override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
            val overlay = animatedOverlay ?: return settings
            val transform = OverlayKeyframeMath.evaluate(overlay, (presentationTimeUs / 1000L - startMs).coerceAtLeast(0L))
            return StaticOverlaySettings.Builder()
                .setOverlayFrameAnchor(0f, 0f)
                .setBackgroundFrameAnchor(
                    (transform.xNormalized * 2f - 1f).coerceIn(-0.9f, 0.9f),
                    (1f - transform.yNormalized * 2f).coerceIn(-0.9f, 0.9f)
                )
                .setScale(transform.scale.coerceIn(0.08f, 1.5f), transform.scale.coerceIn(0.08f, 1.5f))
                .setAlphaScale(transform.opacity.coerceIn(0f, 1f))
                .build()
        }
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
            context,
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
