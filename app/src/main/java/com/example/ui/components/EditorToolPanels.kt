package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.TimecodeFormatter
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ColorGradeConfig
import com.example.data.model.ColorPresets
import com.example.data.model.TextStylePreset
import com.example.data.model.TransitionType
import com.example.data.model.VideoClip
import com.example.data.repository.ProjectModel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ErrorRed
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
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.EditorPanelTab
import java.util.Locale
import kotlin.math.sin

@Composable
fun EditorToolDeck(
    activeTab: EditorPanelTab,
    project: ProjectModel,
    selectedClip: VideoClip?,
    isOnline: Boolean,
    aiTaskState: AiTaskState,
    onSelectTab: (EditorPanelTab) -> Unit,
    onImportMainMedia: () -> Unit,
    onImportPipMedia: () -> Unit,
    onImportAudio: () -> Unit,
    onSplitClip: () -> Unit,
    onTrimClip: (Long, Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRotate90: () -> Unit,
    onToggleMuteClip: () -> Unit,
    onSetTransition: (TransitionType) -> Unit,
    onMoveClip: (Int) -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onSetAspectRatio: (AspectRatioPreset) -> Unit,
    onApplyPreset: (String) -> Unit,
    onApplyGrade: (ColorGradeConfig, Boolean) -> Unit,
    onAddText: (String, TextStylePreset) -> Unit,
    onDeleteText: (String) -> Unit,
    onAddSticker: (String, String) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onDeletePip: (String) -> Unit,
    playheadMs: Long,
    onUpdatePipTransform: (String, Float?, Float?, Float?, Float?) -> Unit,
    onAddPipKeyframe: (String, Long) -> Unit,
    onAudioVolumeChange: (String, Float) -> Unit,
    onAudioTrimAndFadesChange: (String, Long?, Long?, Long?, Long?) -> Unit,
    isRecordingAudio: Boolean,
    onToggleVoiceRecording: () -> Unit,
    onToggleAudioMute: (String) -> Unit,
    onDeleteAudio: (String) -> Unit,
    onRequestAiColor: (String, Boolean) -> Unit,
    onRequestAiCaptions: (String) -> Unit,
    onApplyAiCaptions: (List<com.example.ai.AiCaptionLine>) -> Unit,
    onDismissAiResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSurface)
    ) {
        // Tab selector strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(StudioSurfaceElevated)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditorPanelTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val accent = when (tab) {
                    EditorPanelTab.TIMELINE -> ElectricCyan
                    EditorPanelTab.COLOR -> EmeraldReady
                    EditorPanelTab.TEXT_CANVA -> AmberGold
                    EditorPanelTab.AUDIO -> VividMagenta
                    EditorPanelTab.AI_TOOLS -> VioletAi
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("editor_tab_${tab.name}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) accent.copy(alpha = 0.18f) else StudioSurface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) accent else StudioOutline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when (tab) {
                                EditorPanelTab.TIMELINE -> Icons.Filled.ContentCut
                                EditorPanelTab.COLOR -> Icons.Filled.Palette
                                EditorPanelTab.TEXT_CANVA -> Icons.Filled.TextFields
                                EditorPanelTab.AUDIO -> Icons.Filled.LibraryMusic
                                EditorPanelTab.AI_TOOLS -> Icons.Filled.AutoAwesome
                            },
                            contentDescription = null,
                            tint = if (selected) accent else StudioTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tab.arabicTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) accent else StudioTextPrimary
                        )
                    }
                }
            }
        }

        // Scrollable Tool Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                EditorPanelTab.TIMELINE -> TimelineToolsContent(
                    project = project,
                    selectedClip = selectedClip,
                    onImportMainMedia = onImportMainMedia,
                    onImportPipMedia = onImportPipMedia,
                    onSplitClip = onSplitClip,
                    onTrimClip = onTrimClip,
                    onSpeedChange = onSpeedChange,
                    onRotate90 = onRotate90,
                    onToggleMuteClip = onToggleMuteClip,
                    onSetTransition = onSetTransition,
                    onMoveClip = onMoveClip,
                    onDuplicateClip = onDuplicateClip,
                    onDeleteClip = onDeleteClip,
                    onSetAspectRatio = onSetAspectRatio
                )

                EditorPanelTab.COLOR -> ColorGradingContent(
                    grade = selectedClip?.colorGrade ?: project.timeline.masterColorGrade,
                    onApplyPreset = onApplyPreset,
                    onApplyGrade = onApplyGrade
                )

                EditorPanelTab.TEXT_CANVA -> TextAndCanvaContent(
                    project = project,
                    onAddText = onAddText,
                    onDeleteText = onDeleteText,
                    onAddSticker = onAddSticker,
                    onDeleteSticker = onDeleteSticker,
                    onDeletePip = onDeletePip,
                    playheadMs = playheadMs,
                    onUpdatePipTransform = onUpdatePipTransform,
                    onAddPipKeyframe = onAddPipKeyframe,
                    onImportPipMedia = onImportPipMedia
                )

                EditorPanelTab.AUDIO -> AudioMixerContent(
                    project = project,
                    onImportAudio = onImportAudio,
                    onAudioVolumeChange = onAudioVolumeChange,
                    onAudioTrimAndFadesChange = onAudioTrimAndFadesChange,
                    isRecordingAudio = isRecordingAudio,
                    onToggleVoiceRecording = onToggleVoiceRecording,
                    onToggleAudioMute = onToggleAudioMute,
                    onDeleteAudio = onDeleteAudio
                )

                EditorPanelTab.AI_TOOLS -> AiEditorToolsContent(
                    isOnline = isOnline,
                    aiTaskState = aiTaskState,
                    onRequestAiColor = onRequestAiColor,
                    onRequestAiCaptions = onRequestAiCaptions,
                    onApplyAiColor = { grade -> onApplyGrade(grade, false) },
                    onApplyAiCaptions = onApplyAiCaptions,
                    onDismissAiResult = onDismissAiResult
                )
            }
        }
    }
}

@Composable
private fun TimelineToolsContent(
    project: ProjectModel,
    selectedClip: VideoClip?,
    onImportMainMedia: () -> Unit,
    onImportPipMedia: () -> Unit,
    onSplitClip: () -> Unit,
    onTrimClip: (Long, Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRotate90: () -> Unit,
    onToggleMuteClip: () -> Unit,
    onSetTransition: (TransitionType) -> Unit,
    onMoveClip: (Int) -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onSetAspectRatio: (AspectRatioPreset) -> Unit
) {
    // Quick Pro Action Buttons Row
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProToolButton("استيراد V1", Icons.Filled.AddPhotoAlternate, ElectricCyan, onImportMainMedia, "btn_import_v1")
        ProToolButton("طبقة PIP", Icons.Filled.Layers, VioletAi, onImportPipMedia, "btn_import_pip")
        ProToolButton("قص", Icons.Filled.ContentCut, AmberGold, onSplitClip, "btn_split_clip")
        ProToolButton("تدوير 90°", Icons.Filled.RotateRight, StudioTextPrimary, onRotate90, "btn_rotate")
        ProToolButton(
            label = if (selectedClip?.isMuted == true) "إلغاء كتم" else "كتم الصوت",
            icon = if (selectedClip?.isMuted == true) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            accent = VividMagenta,
            onClick = onToggleMuteClip,
            tag = "btn_mute_clip"
        )
        ProToolButton("تكرار", Icons.Filled.ContentCopy, StudioTextPrimary, onDuplicateClip, "btn_dup")
        ProToolButton("يمين", Icons.AutoMirrored.Filled.KeyboardArrowRight, StudioTextSecondary, { onMoveClip(1) }, "btn_move_right")
        ProToolButton("يسار", Icons.AutoMirrored.Filled.KeyboardArrowLeft, StudioTextSecondary, { onMoveClip(-1) }, "btn_move_left")
        ProToolButton("حذف", Icons.Filled.Delete, ErrorRed, onDeleteClip, "btn_delete_clip")
    }

    if (selectedClip != null) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioSurfaceElevated,
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المقطع المحدد: ${selectedClip.title}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan
                    )
                    Text(
                        text = TimecodeFormatter.formatMs(selectedClip.effectiveDurationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTextSecondary
                    )
                }

                // Trim Range Slider
                if (selectedClip.sourceDurationMs > 600L) {
                    Text(
                        text = "تقليم البداية والنهاية (${TimecodeFormatter.formatShort(selectedClip.trimStartMs)} - ${TimecodeFormatter.formatShort(selectedClip.trimEndMs)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    RangeSlider(
                        value = selectedClip.trimStartMs.toFloat()..selectedClip.trimEndMs.toFloat(),
                        onValueChange = { range ->
                            onTrimClip(range.start.toLong(), range.endInclusive.toLong())
                        },
                        valueRange = 0f..selectedClip.sourceDurationMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricCyan,
                            activeTrackColor = ElectricCyan
                        )
                    )
                }

                // Speed Control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Speed, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                        Text("السرعة", style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { spd ->
                            FilterChip(
                                selected = kotlin.math.abs(selectedClip.speed - spd) < 0.05f,
                                onClick = { onSpeedChange(spd) },
                                label = { Text("${spd}x", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberGold.copy(alpha = 0.2f),
                                    selectedLabelColor = AmberGold
                                )
                            )
                        }
                    }
                }

                // Transitions Strip
                Text("انتقال نهاية المقطع", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TransitionType.entries.filter { it != TransitionType.CROSS_FADE }.forEach { t ->
                        FilterChip(
                            selected = selectedClip.transitionOut == t,
                            onClick = { onSetTransition(t) },
                            label = { Text(t.arabicName, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }
            }
        }
    }

    // Canvas Aspect Ratio Switcher
    Text("مقاس الشاشة (Canvas)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AspectRatioPreset.entries.forEach { ratio ->
            AspectRatioChip(
                preset = ratio,
                selected = project.aspectRatio == ratio,
                onClick = { onSetAspectRatio(ratio) }
            )
        }
    }
}

@Composable
private fun ColorGradingContent(
    grade: ColorGradeConfig,
    onApplyPreset: (String) -> Unit,
    onApplyGrade: (ColorGradeConfig, Boolean) -> Unit
) {
    // Premiere-style RGB Waveform Scope Visualizer
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioVoid,
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioOutline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مؤشر الألوان RGB Scope", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إعادة ضبط", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, modifier = Modifier.clickable {
                        onApplyGrade(ColorGradeConfig(), false)
                    })
                    Text("تطبيق للكل", style = MaterialTheme.typography.labelSmall, color = EmeraldReady, modifier = Modifier.clickable {
                        onApplyGrade(grade, true)
                    })
                }
            }
            Spacer(Modifier.height(6.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                val rShift = grade.temperature * 20f
                val bShift = -grade.temperature * 20f
                val contrastAmp = (1f + grade.contrast).coerceIn(0.4f, 1.8f)
                val baseY = size.height * (0.55f - grade.brightness * 0.45f)

                fun drawChannel(color: Color, phase: Float, shift: Float) {
                    val path = Path()
                    val steps = 48
                    for (i in 0..steps) {
                        val x = (i.toFloat() / steps) * size.width
                        val wave = sin(i * 0.35f + phase) * 14f * contrastAmp
                        val y = (baseY + wave - shift).coerceIn(4f, size.height - 4f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = color.copy(alpha = 0.8f), style = Stroke(width = 2.2f))
                }
                drawChannel(Color(0xFFFF5252), 0f, rShift)
                drawChannel(Color(0xFF10B981), 1.4f, 0f)
                drawChannel(Color(0xFF00E5FF), 2.8f, bShift)
            }
        }
    }

    // LUT Presets Carousel
    Text("فلاتر سينمائية سريعة (LUTs)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ColorPresets.all.forEach { preset ->
            val selected = grade.presetId == preset.id
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onApplyPreset(preset.id) }
                    .testTag("lut_${preset.id}"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) Color(preset.badgeColorHex).copy(alpha = 0.22f) else StudioSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (selected) Color(preset.badgeColorHex) else StudioOutline
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(preset.badgeColorHex))
                    )
                    Text(
                        text = preset.arabicName,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextPrimary
                    )
                }
            }
        }
    }

    // Precision Sliders
    ColorSliderRow("السطوع", grade.brightness, -0.45f..0.45f, ElectricCyan) {
        onApplyGrade(grade.copy(presetId = "custom", brightness = it), false)
    }
    ColorSliderRow("التباين", grade.contrast, -0.45f..0.45f, ElectricCyan) {
        onApplyGrade(grade.copy(presetId = "custom", contrast = it), false)
    }
    ColorSliderRow("تشبع الألوان", grade.saturation, -1.0f..0.8f, VividMagenta) {
        onApplyGrade(grade.copy(presetId = "custom", saturation = it), false)
    }
    ColorSliderRow("حرارة اللون (دافئ/بارد)", grade.temperature, -0.45f..0.45f, AmberGold) {
        onApplyGrade(grade.copy(presetId = "custom", temperature = it), false)
    }
    ColorSliderRow("إطار داكن (Vignette)", grade.vignette, 0f..0.8f, StudioTextSecondary) {
        onApplyGrade(grade.copy(presetId = "custom", vignette = it), false)
    }
}

@Composable
private fun ColorSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            Text(
                text = String.format(Locale.US, "%+.2f", value),
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            )
        )
    }
}

@Composable
private fun TextAndCanvaContent(
    project: ProjectModel,
    onAddText: (String, TextStylePreset) -> Unit,
    onDeleteText: (String) -> Unit,
    onAddSticker: (String, String) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onDeletePip: (String) -> Unit,
    playheadMs: Long,
    onUpdatePipTransform: (String, Float?, Float?, Float?, Float?) -> Unit,
    onAddPipKeyframe: (String, Long) -> Unit,
    onImportPipMedia: () -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(TextStylePreset.NEON_GLOW) }

    OutlinedTextField(
        value = draftText,
        onValueChange = { draftText = it },
        label = { Text("أضف عنوان أو ترجمة (اسحبها فوق الفيديو)") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("text_overlay_input")
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextStylePreset.entries.forEach { preset ->
            FilterChip(
                selected = selectedPreset == preset,
                onClick = { selectedPreset = preset },
                label = { Text(preset.arabicName, style = MaterialTheme.typography.bodySmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberGold.copy(alpha = 0.2f),
                    selectedLabelColor = AmberGold
                )
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                onAddText(draftText.ifBlank { "عنوان استوديو ASYA" }, selectedPreset)
                draftText = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = StudioVoid),
            modifier = Modifier
                .weight(1f)
                .testTag("add_text_overlay_btn")
        ) {
            Icon(Icons.Filled.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("إضافة نص T1")
        }
        OutlinedButton(
            onClick = onImportPipMedia,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("صورة PIP V2")
        }
    }

    Text("ملصقات وشارات كانفا سريعة", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("REC • مباشر" to "REC", "4K ULTRA" to "4K", "اشترك الآن" to "STAR", "جديد" to "SPARK").forEach { (label, key) ->
            FilterChip(
                selected = false,
                onClick = { onAddSticker(label, key) },
                label = { Text(label, style = MaterialTheme.typography.bodySmall) }
            )
        }
    }

    // Active Layers List
    if (project.timeline.textOverlays.isNotEmpty() || project.timeline.stickerOverlays.isNotEmpty() || project.timeline.overlayClips.isNotEmpty()) {
        Text("الطبقات النشطة", style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
        project.timeline.textOverlays.forEach { t ->
            LayerRowItem(
                title = "نص: ${t.text}",
                subtitle = "${TimecodeFormatter.formatShort(t.startMs)} - ${TimecodeFormatter.formatShort(t.endMs)}",
                accent = AmberGold,
                onDelete = { onDeleteText(t.id) }
            )
        }
        project.timeline.stickerOverlays.forEach { s ->
            LayerRowItem(
                title = "ملصق: ${s.label}",
                subtitle = "${TimecodeFormatter.formatShort(s.startMs)} - ${TimecodeFormatter.formatShort(s.endMs)}",
                accent = VividMagenta,
                onDelete = { onDeleteSticker(s.id) }
            )
        }
        project.timeline.overlayClips.forEach { p ->
            Surface(shape = RoundedCornerShape(12.dp), color = StudioSurfaceElevated, border = androidx.compose.foundation.BorderStroke(1.dp, VioletAi.copy(alpha = 0.35f))) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${if (p.mediaType == com.example.data.model.ClipMediaType.VIDEO) "فيديو V2" else "صورة / لوجو"}: ${p.title}", modifier = Modifier.weight(1f), color = StudioTextPrimary, style = MaterialTheme.typography.titleSmall)
                        Text("${p.keyframes.size} KF", color = VioletAi, style = MaterialTheme.typography.labelSmall)
                        IconButton(onClick = { onAddPipKeyframe(p.id, playheadMs) }) {
                            Icon(Icons.Filled.Add, contentDescription = "إضافة نقطة حركة", tint = VioletAi)
                        }
                        IconButton(onClick = { onDeletePip(p.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف طبقة PIP", tint = ErrorRed)
                        }
                    }
                    Text("الموضع الأفقي", color = StudioTextSecondary, style = MaterialTheme.typography.labelSmall)
                    Slider(value = p.xNormalized, onValueChange = { onUpdatePipTransform(p.id, it, null, null, null) }, valueRange = 0.05f..0.95f)
                    Text("الموضع الرأسي", color = StudioTextSecondary, style = MaterialTheme.typography.labelSmall)
                    Slider(value = p.yNormalized, onValueChange = { onUpdatePipTransform(p.id, null, it, null, null) }, valueRange = 0.05f..0.95f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("الحجم", color = StudioTextSecondary, style = MaterialTheme.typography.labelSmall)
                        Slider(modifier = Modifier.weight(1f), value = p.scale, onValueChange = { onUpdatePipTransform(p.id, null, null, it, null) }, valueRange = 0.08f..0.8f)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("الشفافية", color = StudioTextSecondary, style = MaterialTheme.typography.labelSmall)
                        Slider(modifier = Modifier.weight(1f), value = p.opacity, onValueChange = { onUpdatePipTransform(p.id, null, null, null, it) }, valueRange = 0f..1f)
                    }
                    Text("حرّك المؤشر، غيّر الموضع أو الحجم أو الشفافية، ثم اضغط + لحفظ Keyframe.", color = StudioTextMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun AudioMixerContent(
    project: ProjectModel,
    onImportAudio: () -> Unit,
    onAudioVolumeChange: (String, Float) -> Unit,
    onAudioTrimAndFadesChange: (String, Long?, Long?, Long?, Long?) -> Unit,
    isRecordingAudio: Boolean,
    onToggleVoiceRecording: () -> Unit,
    onToggleAudioMute: (String) -> Unit,
    onDeleteAudio: (String) -> Unit
) {
    Button(
        onClick = onImportAudio,
        colors = ButtonDefaults.buttonColors(containerColor = VividMagenta),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("btn_import_audio")
    ) {
        Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("استيراد موسيقى أو تعليق صوتي (MP3/WAV/M4A)")
    }

    Button(
        onClick = onToggleVoiceRecording,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isRecordingAudio) ErrorRed else StudioSurfaceBright,
            contentColor = if (isRecordingAudio) Color.White else VividMagenta
        ),
        modifier = Modifier.fillMaxWidth().testTag("btn_voice_recording")
    ) {
        Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (isRecordingAudio) "إيقاف التسجيل وإضافته إلى A1" else "تسجيل تعليق صوتي بالميكروفون")
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceElevated
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("تقليل ضوضاء الميكروفون", color = StudioTextPrimary, style = MaterialTheme.typography.bodyMedium)
            Text(
                "المعالجة الصوتية المتقدمة قيد التطوير، ولا يتم تفعيلها في هذا الإصدار.",
                color = StudioTextSecondary,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }

    if (project.timeline.audioClips.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StudioSurfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = VividMagenta, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(6.dp))
                Text("لا توجد مسارات صوتية إضافية في A1", style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
            }
        }
    } else {
        project.timeline.audioClips.forEach { audio ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, VividMagenta.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = audio.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            IconButton(onClick = { onToggleAudioMute(audio.id) }) {
                                Icon(
                                    imageVector = if (audio.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                    contentDescription = "كتم المسار الصوتي",
                                    tint = if (audio.isMuted) ErrorRed else VividMagenta
                                )
                            }
                            IconButton(onClick = { onDeleteAudio(audio.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف الصوت", tint = ErrorRed)
                            }
                        }
                    }
                    Slider(
                        value = audio.volume,
                        onValueChange = { onAudioVolumeChange(audio.id, it) },
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = VividMagenta,
                            activeTrackColor = VividMagenta
                        )
                    )
                    Text("مستوى الصوت: ${(audio.volume * 100).toInt()}%", color = StudioTextSecondary, style = MaterialTheme.typography.labelSmall)
                    Text("قص بداية ونهاية المقطع الصوتي", color = StudioTextPrimary, style = MaterialTheme.typography.labelMedium)
                    val safeDuration = audio.sourceDurationMs.coerceAtLeast(500L).toFloat()
                    RangeSlider(
                        value = audio.trimStartMs.toFloat().coerceIn(0f, safeDuration - 500f)..audio.trimEndMs.toFloat().coerceIn(500f, safeDuration),
                        onValueChange = { range ->
                            onAudioTrimAndFadesChange(audio.id, range.start.toLong(), range.endInclusive.toLong(), null, null)
                        },
                        valueRange = 0f..safeDuration,
                        colors = SliderDefaults.colors(thumbColor = VividMagenta, activeTrackColor = VividMagenta)
                    )
                    Text("تلاشي الدخول: ${audio.fadeInMs / 1000f}s", color = StudioTextSecondary, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = audio.fadeInMs.toFloat().coerceIn(0f, audio.effectiveDurationMs.toFloat()),
                        onValueChange = { onAudioTrimAndFadesChange(audio.id, null, null, it.toLong(), null) },
                        valueRange = 0f..audio.effectiveDurationMs.coerceAtLeast(500L).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = VividMagenta, activeTrackColor = VividMagenta)
                    )
                    Text("تلاشي الخروج: ${audio.fadeOutMs / 1000f}s", color = StudioTextSecondary, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = audio.fadeOutMs.toFloat().coerceIn(0f, audio.effectiveDurationMs.toFloat()),
                        onValueChange = { onAudioTrimAndFadesChange(audio.id, null, null, null, it.toLong()) },
                        valueRange = 0f..audio.effectiveDurationMs.coerceAtLeast(500L).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = VividMagenta, activeTrackColor = VividMagenta)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiEditorToolsContent(
    isOnline: Boolean,
    aiTaskState: AiTaskState,
    onRequestAiColor: (String, Boolean) -> Unit,
    onRequestAiCaptions: (String) -> Unit,
    onApplyAiColor: (ColorGradeConfig) -> Unit,
    onApplyAiCaptions: (List<com.example.ai.AiCaptionLine>) -> Unit,
    onDismissAiResult: () -> Unit
) {
    var colorPrompt by remember { mutableStateOf("أجواء سينمائية دافئة مع تباين عميق") }
    var analyzeFrame by remember { mutableStateOf(true) }
    var captionTopic by remember { mutableStateOf("") }

    ConnectivityStatusPill(isOnline = isOnline)

    if (!isOnline) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StudioSurfaceElevated,
            border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f))
        ) {
            Text(
                text = "وضع عدم الاتصال: أدوات القص والألوان اليدوية والكتابة والتصدير تعمل بالكامل. اتصل بالإنترنت لتشغيل مصحح الألوان والترجمة بالذكاء الاصطناعي.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary,
                modifier = Modifier.padding(12.dp)
            )
        }
    }

    // AI Colorist Card
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, VioletAi.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletAi, modifier = Modifier.size(18.dp))
                Text("مصحح الألوان بالذكاء الاصطناعي", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            }
            OutlinedTextField(
                value = colorPrompt,
                onValueChange = { colorPrompt = it },
                label = { Text("اوصف الطابع اللوني المطلوب") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("تحليل لقطة الفيديو الحالية", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                Switch(checked = analyzeFrame, onCheckedChange = { analyzeFrame = it })
            }
            Button(
                onClick = { onRequestAiColor(colorPrompt, analyzeFrame) },
                enabled = isOnline && aiTaskState !is AiTaskState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = VioletAi),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("اقتراح تدرج ألوان ذكي")
            }
        }
    }

    // AI Captions Card
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Subtitles, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("توليد عناوين وترجمة زمنية تلقائية", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            }
            OutlinedTextField(
                value = captionTopic,
                onValueChange = { captionTopic = it },
                label = { Text("موضوع الفيديو (مثال: مراجعة هاتف جديد)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onRequestAiCaptions(captionTopic.ifBlank { "محتوى إبداعي ملهم" }) },
                enabled = isOnline && aiTaskState !is AiTaskState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioVoid),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("توليد وإدراج في المسار T1")
            }
        }
    }

    // AI Result State Banner
    when (aiTaskState) {
        AiTaskState.Idle -> Unit
        AiTaskState.Loading -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = VioletAi)
                Spacer(Modifier.width(10.dp))
                Text("جاري التحليل بالذكاء الاصطناعي...", style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
            }
        }

        is AiTaskState.ColorReady -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VioletAi.copy(alpha = 0.16f),
                border = androidx.compose.foundation.BorderStroke(1.dp, VioletAi)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(aiTaskState.suggestion.lookTitle, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                    Text(aiTaskState.suggestion.rationale, style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onApplyAiColor(aiTaskState.suggestion.grade)
                                onDismissAiResult()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = StudioVoid)
                        ) {
                            Text("تطبيق على المقطع")
                        }
                        OutlinedButton(onClick = onDismissAiResult) {
                            Text("تجاهل")
                        }
                    }
                }
            }
        }

        is AiTaskState.CaptionsReady -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElectricCyan.copy(alpha = 0.14f),
                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("تم توليد ${aiTaskState.lines.size} عناوين زمنية:", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                    aiTaskState.lines.forEach { line ->
                        Text(
                            text = "• ${TimecodeFormatter.formatShort(line.startMs)}: ${line.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextPrimary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onApplyAiCaptions(aiTaskState.lines) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioVoid)
                        ) {
                            Text("إضافة جميع العناوين")
                        }
                        OutlinedButton(onClick = onDismissAiResult) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }

        is AiTaskState.Error -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ErrorRed.copy(alpha = 0.15f),
                border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(aiTaskState.message, style = MaterialTheme.typography.bodySmall, color = ErrorRed, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismissAiResult) {
                        Icon(Icons.Filled.Refresh, contentDescription = "إغلاق التنبيه", tint = ErrorRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProToolButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioOutline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = StudioTextPrimary)
        }
    }
}

@Composable
private fun LayerRowItem(
    title: String,
    subtitle: String,
    accent: Color,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioBackground,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "حذف الطبقة", tint = ErrorRed)
            }
        }
    }
}
