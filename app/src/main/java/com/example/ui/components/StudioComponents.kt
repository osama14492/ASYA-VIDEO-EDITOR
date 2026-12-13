package com.example.ui.components

import com.example.core.OverlayKeyframeMath
import com.example.core.VideoLayoutMath
import com.example.data.model.VideoCompositionLayout

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ClipMediaType
import com.example.data.model.ColorGradeConfig
import com.example.data.model.OverlayClip
import com.example.data.model.StickerOverlayClip
import com.example.data.model.TextOverlayClip
import com.example.data.model.VideoClip
import com.example.data.repository.ProjectModel
import com.example.media.ColorFilterEffectFactory
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.VividMagenta
import kotlin.math.roundToInt

@Composable
fun ConnectivityStatusPill(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isOnline) ElectricCyan.copy(alpha = 0.14f) else EmeraldContainer
    val contentColor = if (isOnline) ElectricCyan else EmeraldReady
    val icon = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff
    val label = if (isOnline) "AI متصل + مونتاج أوفلاين" else "وضع أوفلاين • المونتاج نشط"

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, contentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor
            )
        }
    }
}

@Composable
fun AspectRatioChip(
    preset: AspectRatioPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) ElectricCyan else StudioOutline
    val bg = if (selected) ElectricCyan.copy(alpha = 0.15f) else StudioSurfaceElevated
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("aspect_chip_${preset.name}"),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = (18f * preset.ratioValue.coerceIn(0.55f, 1.8f)).dp, height = 16.dp)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) ElectricCyan else StudioTextSecondary,
                        shape = RoundedCornerShape(3.dp)
                    )
            )
            Text(
                text = preset.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ElectricCyan else StudioTextPrimary
            )
            Text(
                text = preset.arabicTag,
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary
            )
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun VideoPreviewMonitor(
    project: ProjectModel,
    playheadMs: Long,
    isPlaying: Boolean,
    selectedTextId: String?,
    onSelectText: (String) -> Unit,
    onDragText: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeWindow = remember(project.timeline.mainClips, playheadMs) {
        findClipAtPlayhead(project.timeline.mainClips, playheadMs)
    }
    val activeClip = activeWindow?.first
    val offsetInClipMs = activeWindow?.second ?: 0L

    val mergedGrade = remember(activeClip?.colorGrade, project.timeline.masterColorGrade) {
        ColorFilterEffectFactory.mergeGrades(
            activeClip?.colorGrade ?: ColorGradeConfig(),
            project.timeline.masterColorGrade
        )
    }
    val colorMatrix = remember(mergedGrade) {
        ColorFilterEffectFactory.toComposeColorMatrix(mergedGrade)
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    // Keep a synchronized preview player for every external A1 audio clip.
    val audioPreviewPlayers = remember(project.timeline.audioClips) {
        project.timeline.audioClips.associate { clip ->
            val item = MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 500L))
                        .build()
                )
                .build()
            clip.id to ExoPlayer.Builder(context).build().apply {
                setMediaItem(item)
                prepare()
            }
        }
    }

    DisposableEffect(audioPreviewPlayers) {
        onDispose { audioPreviewPlayers.values.forEach { it.release() } }
    }

    LaunchedEffect(audioPreviewPlayers, project.timeline.audioClips, playheadMs, isPlaying) {
        project.timeline.audioClips.forEach { clip ->
            val player = audioPreviewPlayers[clip.id] ?: return@forEach
            val offsetMs = playheadMs - clip.startOffsetMs
            val active = !clip.isMuted && offsetMs >= 0L && offsetMs < clip.effectiveDurationMs
            if (active) {
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                if (kotlin.math.abs(player.currentPosition - offsetMs) > 140L) {
                    player.seekTo(offsetMs.coerceAtLeast(0L))
                }
                val fadeInGain = if (clip.fadeInMs > 0L) {
                    (offsetMs.toFloat() / clip.fadeInMs).coerceIn(0f, 1f)
                } else 1f
                val remainingMs = clip.effectiveDurationMs - offsetMs
                val fadeOutGain = if (clip.fadeOutMs > 0L) {
                    (remainingMs.toFloat() / clip.fadeOutMs).coerceIn(0f, 1f)
                } else 1f
                player.volume = (clip.volume * minOf(fadeInGain, fadeOutGain)).coerceIn(0f, 1f)
                player.playWhenReady = isPlaying
            } else {
                player.playWhenReady = false
            }
        }
    }

    var loadedClipKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeClip?.id, activeClip?.uriString, activeClip?.trimStartMs, activeClip?.trimEndMs) {
        if (activeClip != null && activeClip.mediaType == ClipMediaType.VIDEO) {
            val key = "${activeClip.id}_${activeClip.trimStartMs}_${activeClip.trimEndMs}"
            if (loadedClipKey != key) {
                loadedClipKey = key
                val mediaItem = MediaItem.Builder()
                    .setUri(Uri.parse(activeClip.uriString))
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(activeClip.trimStartMs)
                            .setEndPositionMs(activeClip.trimEndMs.coerceAtLeast(activeClip.trimStartMs + 300L))
                            .build()
                    )
                    .build()
                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
            }
            exoPlayer.volume = if (activeClip.isMuted) 0f else activeClip.volume.coerceIn(0f, 1f)
            exoPlayer.setPlaybackSpeed(activeClip.speed.coerceIn(0.25f, 4.0f))
        } else {
            loadedClipKey = null
            exoPlayer.pause()
        }
    }

    LaunchedEffect(isPlaying, activeClip?.id) {
        if (activeClip != null && activeClip.mediaType == ClipMediaType.VIDEO) {
            exoPlayer.playWhenReady = isPlaying
        } else {
            exoPlayer.playWhenReady = false
        }
    }

    LaunchedEffect(playheadMs, isPlaying, activeClip?.id) {
        if (activeClip != null && activeClip.mediaType == ClipMediaType.VIDEO && !isPlaying) {
            val targetPos = (offsetInClipMs * activeClip.speed).toLong()
                .coerceIn(0L, activeClip.trimmedSourceMs)
            if (kotlin.math.abs(exoPlayer.currentPosition - targetPos) > 120L) {
                exoPlayer.seekTo(targetPos)
            }
        }
    }

    val visibleOverlays = remember(project.timeline.overlayClips, playheadMs) {
        project.timeline.overlayClips.filter { playheadMs in it.startMs..it.endMs }
    }
    val visibleTexts = remember(project.timeline.textOverlays, playheadMs) {
        project.timeline.textOverlays.filter { playheadMs in it.startMs..it.endMs }
    }
    val visibleStickers = remember(project.timeline.stickerOverlays, playheadMs) {
        project.timeline.stickerOverlays.filter { playheadMs in it.startMs..it.endMs }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioVoid)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(project.aspectRatio.ratioValue, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black)
                .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                .clipToBounds()
        ) {
            val frameWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val frameHeightPx = with(LocalDensity.current) { maxHeight.toPx() }
            val videoPipClips = remember(project.timeline.overlayClips) {
                project.timeline.overlayClips.filter { it.mediaType == ClipMediaType.VIDEO }
            }
            val totalVideoInputs = videoPipClips.size + 1
            val mainLayoutCell = VideoLayoutMath.cell(project.timeline.videoCompositionLayout, 0, totalVideoInputs)

            if (activeClip == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MovieCreation,
                        contentDescription = null,
                        tint = ElectricCyan.copy(alpha = 0.65f),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "استورد فيديو أو صورة للبدء",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioTextSecondary
                    )
                }
            } else if (activeClip.mediaType == ClipMediaType.IMAGE) {
                AsyncImage(
                    model = Uri.parse(activeClip.uriString),
                    contentDescription = activeClip.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(colorMatrix),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = activeClip.rotationDegrees
                            if (project.timeline.videoCompositionLayout != VideoCompositionLayout.FREE) {
                                scaleX = mainLayoutCell.scale
                                scaleY = mainLayoutCell.scale
                                translationX = (mainLayoutCell.xNormalized - 0.5f) * frameWidthPx
                                translationY = (mainLayoutCell.yNormalized - 0.5f) * frameHeightPx
                            }
                        }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = activeClip.rotationDegrees
                            if (project.timeline.videoCompositionLayout != VideoCompositionLayout.FREE) {
                                scaleX = mainLayoutCell.scale
                                scaleY = mainLayoutCell.scale
                                translationX = (mainLayoutCell.xNormalized - 0.5f) * frameWidthPx
                                translationY = (mainLayoutCell.yNormalized - 0.5f) * frameHeightPx
                            }
                        }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer) view.player = exoPlayer
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    // Subtle live color tint preview layer when user tweaks LUT sliders on video
                    if (!mergedGrade.isDefault) {
                        val tintAlpha = (kotlin.math.abs(mergedGrade.temperature) * 0.28f +
                            kotlin.math.abs(mergedGrade.saturation) * 0.10f).coerceIn(0f, 0.25f)
                        val tintColor = when {
                            mergedGrade.saturation <= -0.8f -> Color.Gray.copy(alpha = 0.35f)
                            mergedGrade.temperature > 0.05f -> Color(0xFFFF9800).copy(alpha = tintAlpha)
                            mergedGrade.temperature < -0.05f -> Color(0xFF00E5FF).copy(alpha = tintAlpha)
                            else -> Color.Transparent
                        }
                        if (tintColor != Color.Transparent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tintColor)
                            )
                        }
                    }
                }
            }

            // Vignette Layer
            if (mergedGrade.vignette > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = (mergedGrade.vignette * 0.85f).coerceIn(0f, 0.85f))
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.maxDimension * 0.72f
                        )
                    )
                }
            }

            // V2 Picture-in-Picture Overlay Layer
            visibleOverlays.forEach { pip ->
                PipOverlayPreview(
                    overlay = pip,
                    frameWidthPx = frameWidthPx,
                    frameHeightPx = frameHeightPx,
                    playheadMs = playheadMs,
                    isPlaying = isPlaying,
                    layout = project.timeline.videoCompositionLayout,
                    videoInputIndex = videoPipClips.indexOfFirst { it.id == pip.id } + 1,
                    totalVideoInputs = totalVideoInputs
                )
            }

            // Canva-style Stickers
            visibleStickers.forEach { sticker ->
                StickerBadgePreview(
                    sticker = sticker,
                    frameWidthPx = frameWidthPx,
                    frameHeightPx = frameHeightPx
                )
            }

            // T1 Draggable Canva Text Overlays
            visibleTexts.forEach { overlay ->
                val isSelected = overlay.id == selectedTextId
                val posX = (overlay.xNormalized * frameWidthPx).roundToInt()
                val posY = (overlay.yNormalized * frameHeightPx).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset((posX - 80).coerceIn(0, (frameWidthPx - 140).toInt().coerceAtLeast(0)), (posY - 24).coerceIn(0, (frameHeightPx - 48).toInt().coerceAtLeast(0))) }
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(overlay.backgroundHex))
                        .then(
                            if (isSelected) {
                                Modifier.border(1.5.dp, AmberGold, RoundedCornerShape(8.dp))
                            } else Modifier
                        )
                        .pointerInput(overlay.id, frameWidthPx, frameHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val newX = overlay.xNormalized + (dragAmount.x / frameWidthPx.coerceAtLeast(1f))
                                val newY = overlay.yNormalized + (dragAmount.y / frameHeightPx.coerceAtLeast(1f))
                                onDragText(overlay.id, newX, newY)
                            }
                        }
                        .clickable { onSelectText(overlay.id) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = overlay.text,
                        color = Color(overlay.colorHex),
                        fontSize = (overlay.fontSizeSp * 0.72f).sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Aspect ratio badge pill in top corner
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                shape = RoundedCornerShape(6.dp),
                color = StudioVoid.copy(alpha = 0.72f)
            ) {
                Text(
                    text = "${project.aspectRatio.label} • ${project.fps}fps",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun PipOverlayPreview(
    overlay: OverlayClip,
    frameWidthPx: Float,
    frameHeightPx: Float,
    playheadMs: Long,
    isPlaying: Boolean,
    layout: VideoCompositionLayout,
    videoInputIndex: Int,
    totalVideoInputs: Int
) {
    val context = LocalContext.current
    val transform = OverlayKeyframeMath.evaluate(overlay, (playheadMs - overlay.startMs).coerceAtLeast(0L))
    val layoutCell = if (overlay.mediaType == ClipMediaType.VIDEO && layout != VideoCompositionLayout.FREE) {
        VideoLayoutMath.cell(layout, videoInputIndex, totalVideoInputs)
    } else null
    val displayX = layoutCell?.xNormalized ?: transform.xNormalized
    val displayY = layoutCell?.yNormalized ?: transform.yNormalized
    val displayScale = layoutCell?.scale ?: transform.scale
    val boxSizeDp = (74f * displayScale / 0.34f).coerceIn(24f, 280f).dp
    val density = LocalDensity.current
    val boxWidthDp = if (layoutCell != null) with(density) { (frameWidthPx * layoutCell.scale).toDp() } else boxSizeDp
    val boxHeightDp = if (layoutCell != null) with(density) { (frameHeightPx * layoutCell.scale).toDp() } else boxSizeDp
    val boxWidthPx = with(density) { boxWidthDp.toPx() }
    val boxHeightPx = with(density) { boxHeightDp.toPx() }
    val xPx = (displayX * frameWidthPx - boxWidthPx / 2f).roundToInt()
        .coerceIn(0, (frameWidthPx - boxWidthPx).roundToInt().coerceAtLeast(0))
    val yPx = (displayY * frameHeightPx - boxHeightPx / 2f).roundToInt()
        .coerceIn(0, (frameHeightPx - boxHeightPx).roundToInt().coerceAtLeast(0))
    val pipPlayer = remember(overlay.uriString, overlay.mediaType) {
        if (overlay.mediaType == ClipMediaType.VIDEO) {
            ExoPlayer.Builder(context).build().apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_OFF
                setMediaItem(MediaItem.fromUri(Uri.parse(overlay.uriString)))
                prepare()
            }
        } else null
    }
    DisposableEffect(pipPlayer) {
        onDispose { pipPlayer?.release() }
    }
    LaunchedEffect(pipPlayer, playheadMs, isPlaying) {
        pipPlayer?.let { player ->
            val target = (playheadMs - overlay.startMs).coerceAtLeast(0L)
            if (kotlin.math.abs(player.currentPosition - target) > 180L) player.seekTo(target)
            player.playWhenReady = isPlaying
        }
    }
    Box(
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .width(boxWidthDp)
            .height(boxHeightDp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.5.dp, ElectricCyan, RoundedCornerShape(8.dp))
            .graphicsLayer { alpha = if (layoutCell != null) 1f else transform.opacity.coerceIn(0f, 1f) }
            .background(StudioSurface)
    ) {
        if (pipPlayer != null) {
            AndroidView(
                factory = { ctx -> PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    player = pipPlayer
                } },
                update = { view -> if (view.player !== pipPlayer) view.player = pipPlayer },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = Uri.parse(overlay.uriString),
                contentDescription = overlay.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun StickerBadgePreview(
    sticker: StickerOverlayClip,
    frameWidthPx: Float,
    frameHeightPx: Float
) {
    val xPx = (sticker.xNormalized * frameWidthPx).roundToInt().coerceIn(8, (frameWidthPx - 110f).toInt().coerceAtLeast(8))
    val yPx = (sticker.yNormalized * frameHeightPx).roundToInt().coerceIn(8, (frameHeightPx - 48f).toInt().coerceAtLeast(8))
    Surface(
        modifier = Modifier.offset { IntOffset(xPx, yPx) },
        shape = RoundedCornerShape(50),
        color = VividMagenta.copy(alpha = 0.9f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = when (sticker.iconKey) {
                    "REC" -> Icons.Filled.Videocam
                    "STAR" -> Icons.Filled.Star
                    else -> Icons.Filled.MovieCreation
                },
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = sticker.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

private fun findClipAtPlayhead(
    clips: List<VideoClip>,
    playheadMs: Long
): Pair<VideoClip, Long>? {
    if (clips.isEmpty()) return null
    var cursor = 0L
    for (clip in clips) {
        val dur = clip.effectiveDurationMs
        if (playheadMs <= cursor + dur) {
            return clip to (playheadMs - cursor).coerceAtLeast(0L)
        }
        cursor += dur
    }
    val last = clips.last()
    return last to last.effectiveDurationMs
}
