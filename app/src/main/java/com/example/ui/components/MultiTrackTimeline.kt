package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.core.TimecodeFormatter
import com.example.core.TimelineEditingMath
import com.example.data.model.AudioTrackClip
import com.example.data.model.OverlayClip
import com.example.data.model.TextOverlayClip
import com.example.data.model.TransitionType
import com.example.data.model.VideoClip
import com.example.data.repository.ProjectModel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceBright
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.VioletAi
import com.example.ui.theme.VividMagenta
import com.example.ui.theme.VividMagentaContainer
import java.io.File
import kotlin.math.sin

@Composable
fun MultiTrackTimeline(
    project: ProjectModel,
    playheadMs: Long,
    isPlaying: Boolean,
    timelineZoom: Float,
    selectedClipId: String?,
    selectedTextId: String?,
    selectedAudioId: String?,
    onTogglePlay: () -> Unit,
    onStopPlayback: () -> Unit,
    onSplitAtPlayhead: () -> Unit,
    onMoveAudioClip: (String, Long) -> Unit,
    onMoveOverlayClip: (String, Long) -> Unit,
    onSeekMs: (Long) -> Unit,
    onZoomChange: (Float) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectText: (String) -> Unit,
    onSelectAudio: (String) -> Unit,
    onAddMainClip: () -> Unit,
    onMoveMainClip: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pxPerSecDp = (46f * timelineZoom).dp
    val density = LocalDensity.current
    val pxPerSec = with(density) { pxPerSecDp.toPx() }
    val mainClipWidthsPx = project.timeline.mainClips.map { clip ->
        ((clip.effectiveDurationMs / 1000f) * pxPerSec)
            .coerceAtLeast(with(density) { 48.dp.toPx() })
    }
    val totalMs = project.totalDurationMs.coerceAtLeast(8000L)
    val totalWidthDp: Dp = ((totalMs / 1000f) * pxPerSecDp.value).dp + 120.dp
    val scrollState = rememberScrollState()

    LaunchedEffect(playheadMs, isPlaying) {
        if (isPlaying) {
            val targetPx = ((playheadMs / 1000f) * pxPerSec - 240f).toInt().coerceAtLeast(0)
            scrollState.scrollTo(targetPx)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSurface)
    ) {
        // Transport & Timecode Control Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSurfaceElevated)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ElectricCyan,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onTogglePlay)
                        .testTag("play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = StudioVoid,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(onClick = onStopPlayback, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Stop, contentDescription = "إيقاف نهائي والعودة للبداية", tint = StudioTextSecondary)
                }
                IconButton(onClick = onSplitAtPlayhead, modifier = Modifier.size(36.dp).testTag("split_at_playhead_button")) {
                    Icon(Icons.Filled.ContentCut, contentDescription = "قص عند مؤشر التشغيل", tint = AmberGold)
                }
                Spacer(Modifier.width(2.dp))
                Text(
                    text = TimecodeFormatter.formatMs(playheadMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Text(
                    text = "/ ${TimecodeFormatter.formatMs(project.totalDurationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextMuted
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onZoomChange(timelineZoom - 0.25f) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomOut,
                        contentDescription = "تصغير التايم لاين",
                        tint = StudioTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f", timelineZoom)}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextSecondary
                )
                IconButton(
                    onClick = { onZoomChange(timelineZoom + 0.25f) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = "تكبير التايم لاين",
                        tint = StudioTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Scrollable Multi-Track Canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp)
                .background(StudioBackground)
        ) {
            // Fixed Left Track Label Column
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .background(StudioSurfaceElevated)
                    .border(0.5.dp, StudioOutline),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.height(24.dp))
                TrackBadgeCell("V1", ElectricCyan, Icons.Filled.Movie, modifier = Modifier.height(62.dp))
                TrackBadgeCell("V2", VioletAi, Icons.Filled.Layers, modifier = Modifier.height(34.dp))
                TrackBadgeCell("T1", AmberGold, Icons.Filled.TextFields, modifier = Modifier.height(34.dp))
                TrackBadgeCell("A1", VividMagenta, Icons.Filled.GraphicEq, modifier = Modifier.height(42.dp))
            }

            // Horizontal Scrollable Timeline Tracks + Playhead
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(scrollState)
            ) {
                Box(
                    modifier = Modifier
                        .width(totalWidthDp)
                        .fillMaxHeight()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Ruler Strip (Tap to scrub)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp)
                                .background(StudioSurface)
                                .pointerInput(pxPerSec) {
                                    detectTapGestures { offset ->
                                        val tappedMs = ((offset.x / pxPerSec) * 1000f).toLong()
                                        onSeekMs(tappedMs)
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stepPx = pxPerSec
                                val seconds = (totalMs / 1000L).toInt() + 2
                                for (s in 0..seconds) {
                                    val x = s * stepPx
                                    drawLine(
                                        color = StudioTextMuted,
                                        start = Offset(x, size.height * 0.45f),
                                        end = Offset(x, size.height),
                                        strokeWidth = 1.5f
                                    )
                                    val halfX = x + stepPx / 2f
                                    drawLine(
                                        color = StudioOutline,
                                        start = Offset(halfX, size.height * 0.72f),
                                        end = Offset(halfX, size.height),
                                        strokeWidth = 1f
                                    )
                                }
                            }
                            val secondsCount = (totalMs / 1000L).toInt() + 1
                            for (s in 0..secondsCount step 2) {
                                Text(
                                    text = "${s}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextMuted,
                                    modifier = Modifier
                                        .offset(x = (s * pxPerSecDp.value + 4f).dp, y = 2.dp)
                                )
                            }
                        }

                        // V1 Main Video Track
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            project.timeline.mainClips.forEachIndexed { index, clip ->
                                val widthDp = ((clip.effectiveDurationMs / 1000f) * pxPerSecDp.value).dp
                                    .coerceAtLeast(48.dp)
                                VideoClipBlock(
                                    clip = clip,
                                    widthDp = widthDp,
                                    selected = clip.id == selectedClipId,
                                    index = index,
                                    onClick = { onSelectClip(clip.id) },
                                    onMoveTo = { dragDeltaPx ->
                                        val target = TimelineEditingMath.findDropTargetIndex(
                                            widthsPx = mainClipWidthsPx,
                                            fromIndex = index,
                                            dragDeltaPx = dragDeltaPx
                                        )
                                        if (target >= 0) onMoveMainClip(index, target)
                                    }
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAddMainClip)
                                    .testTag("timeline_add_clip_button"),
                                color = StudioSurfaceBright,
                                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.import_media),
                                        tint = ElectricCyan
                                    )
                                }
                            }
                        }

                        // V2 Overlay PIP Track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(StudioSurface.copy(alpha = 0.45f))
                        ) {
                            project.timeline.overlayClips.forEach { pip ->
                                PipTrackBlock(
                                    overlay = pip,
                                    pxPerSecDp = pxPerSecDp,
                                    onMove = { deltaMs -> onMoveOverlayClip(pip.id, pip.startMs + deltaMs) }
                                )
                            }
                        }

                        // T1 Canva Text & Graphics Track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(StudioBackground)
                        ) {
                            project.timeline.textOverlays.forEach { textItem ->
                                TextTrackBlock(
                                    item = textItem,
                                    pxPerSecDp = pxPerSecDp,
                                    selected = textItem.id == selectedTextId,
                                    onClick = { onSelectText(textItem.id) }
                                )
                            }
                        }

                        // A1 Audio & Music Track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .background(StudioSurface.copy(alpha = 0.4f))
                        ) {
                            project.timeline.audioClips.forEach { audio ->
                                AudioTrackBlock(
                                    audio = audio,
                                    pxPerSecDp = pxPerSecDp,
                                    selected = audio.id == selectedAudioId,
                                    onClick = { onSelectAudio(audio.id) },
                                    onMove = { deltaMs -> onMoveAudioClip(audio.id, audio.startOffsetMs + deltaMs) }
                                )
                            }
                        }
                    }

                    // Electric Cyan Playhead Needle
                    val playheadX = ((playheadMs / 1000f) * pxPerSecDp.value).dp
                    Column(
                        modifier = Modifier
                            .offset(x = playheadX - 6.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan)
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(ElectricCyan)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackBadgeCell(
    code: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = code,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}

@Composable
private fun VideoClipBlock(
    clip: VideoClip,
    widthDp: Dp,
    selected: Boolean,
    index: Int,
    onClick: () -> Unit,
    onMoveTo: (Float) -> Unit
) {
    val borderColor = if (selected) ElectricCyan else StudioOutline
    Box(
        modifier = Modifier
            .pointerInput(index) {
                var dragDistanceX = 0f
                detectDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(dragDistanceX) >= 8f) onMoveTo(dragDistanceX)
                        dragDistanceX = 0f
                    },
                    onDragCancel = { dragDistanceX = 0f },
                    onDrag = { change, amount ->
                        dragDistanceX += amount.x
                        change.consume()
                    }
                )
            }
            .width(widthDp)
            .fillMaxHeight()
            .padding(end = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ElectricCyanContainer)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        // Filmstrip thumbnails
        if (clip.thumbnailPaths.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxSize()) {
                clip.thumbnailPaths.take(4).forEach { path ->
                    Image(
                        painter = rememberAsyncImagePainter(File(path)),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        }

        // Info Badges
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = clip.title,
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (!clip.colorGrade.isDefault) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(11.dp)
                    )
                }
                if (clip.isMuted) {
                    Icon(
                        imageVector = Icons.Filled.VolumeOff,
                        contentDescription = null,
                        tint = VividMagenta,
                        modifier = Modifier.size(11.dp)
                    )
                }
                if (clip.speed != 1.0f) {
                    Text(
                        text = "${clip.speed}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
        }

        if (clip.transitionOut != TransitionType.NONE) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(AmberGold)
            )
        }
    }
}

@Composable
private fun PipTrackBlock(
    overlay: OverlayClip,
    pxPerSecDp: Dp,
    onMove: (Long) -> Unit
) {
    val density = LocalDensity.current.density
    val startDp = ((overlay.startMs / 1000f) * pxPerSecDp.value).dp
    val widthDp = ((overlay.durationMs / 1000f) * pxPerSecDp.value).dp.coerceAtLeast(36.dp)
    Box(
        modifier = Modifier
            .offset(x = startDp, y = 4.dp)
            .pointerInput(overlay.id, pxPerSecDp) {
                var dragPx = 0f
                detectDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(dragPx) >= 3f) {
                            onMove((dragPx / (pxPerSecDp.value * density).coerceAtLeast(1f) * 1000f).toLong())
                        }
                        dragPx = 0f
                    },
                    onDragCancel = { dragPx = 0f },
                    onDrag = { change, amount -> dragPx += amount.x; change.consume() }
                )
            }
            .width(widthDp)
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(VioletAi.copy(alpha = 0.28f))
            .border(1.dp, VioletAi, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = "PIP: ${overlay.title}",
            style = MaterialTheme.typography.labelSmall,
            color = StudioTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TextTrackBlock(
    item: TextOverlayClip,
    pxPerSecDp: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    val startDp = ((item.startMs / 1000f) * pxPerSecDp.value).dp
    val durMs = (item.endMs - item.startMs).coerceAtLeast(500L)
    val widthDp = ((durMs / 1000f) * pxPerSecDp.value).dp.coerceAtLeast(40.dp)
    Box(
        modifier = Modifier
            .offset(x = startDp, y = 4.dp)
            .width(widthDp)
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(AmberGoldContainer)
            .border(if (selected) 1.5.dp else 1.dp, AmberGold, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = item.text,
            style = MaterialTheme.typography.labelSmall,
            color = AmberGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AudioTrackBlock(
    audio: AudioTrackClip,
    pxPerSecDp: Dp,
    selected: Boolean,
    onClick: () -> Unit,
    onMove: (Long) -> Unit
) {
    val density = LocalDensity.current.density
    val startDp = ((audio.startOffsetMs / 1000f) * pxPerSecDp.value).dp
    val widthDp = ((audio.effectiveDurationMs / 1000f) * pxPerSecDp.value).dp.coerceAtLeast(48.dp)
    Box(
        modifier = Modifier
            .offset(x = startDp, y = 4.dp)
            .pointerInput(audio.id, pxPerSecDp) {
                var dragPx = 0f
                detectDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(dragPx) >= 3f) {
                            onMove((dragPx / (pxPerSecDp.value * density).coerceAtLeast(1f) * 1000f).toLong())
                        }
                        dragPx = 0f
                    },
                    onDragCancel = { dragPx = 0f },
                    onDrag = { change, amount -> dragPx += amount.x; change.consume() }
                )
            }
            .width(widthDp)
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(VividMagentaContainer)
            .border(if (selected) 1.5.dp else 1.dp, VividMagenta, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barSpacing = 6f
            val count = (size.width / barSpacing).toInt().coerceAtLeast(4)
            for (i in 0 until count) {
                val amp = 0.25f + 0.65f * kotlin.math.abs(sin(i * 0.7f))
                val h = size.height * amp * if (audio.isMuted) 0.2f else 0.7f
                val x = i * barSpacing + 2f
                drawLine(
                    color = VividMagenta.copy(alpha = 0.55f),
                    start = Offset(x, size.height / 2f - h / 2f),
                    end = Offset(x, size.height / 2f + h / 2f),
                    strokeWidth = 2.5f
                )
            }
        }
        Text(
            text = audio.title,
            style = MaterialTheme.typography.labelSmall,
            color = StudioTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
