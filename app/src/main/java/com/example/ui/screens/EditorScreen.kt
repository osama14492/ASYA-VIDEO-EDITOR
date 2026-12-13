package com.example.ui.screens

import android.widget.Toast
import android.Manifest
import android.content.pm.PackageManager
import java.nio.charset.StandardCharsets
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.viewmodel.EditorPanelTab
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import com.example.R
import com.example.media.AsyaMediaEngine
import com.example.ui.components.EditorToolDeck
import com.example.ui.components.ExportBottomSheet
import com.example.ui.components.MultiTrackTimeline
import com.example.ui.components.VideoPreviewMonitor
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceBright
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVoid
import com.example.ui.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun EditorScreen(
    projectId: String,
    onNavigateBack: () -> Unit,
    viewModel: EditorViewModel = viewModel()
) {
    val context = LocalContext.current
    val project by viewModel.project.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val selectedTextId by viewModel.selectedTextId.collectAsStateWithLifecycle()
    val selectedAudioId by viewModel.selectedAudioId.collectAsStateWithLifecycle()
    val isRecordingAudio by viewModel.isRecordingAudio.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val timelineZoom by viewModel.timelineZoom.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val aiTaskState by viewModel.aiTaskState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val defaultSettings by viewModel.defaultExportSettings.collectAsStateWithLifecycle()
    val statusToast by viewModel.statusToast.collectAsStateWithLifecycle()

    var showExportSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    LaunchedEffect(statusToast) {
        statusToast?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    BackHandler {
        viewModel.pausePlayback()
        onNavigateBack()
    }

    val mainMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        viewModel.importMainMedia(uris)
    }

    val pipMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importOverlayPipMedia(uris)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importAudioTrack(uri)
    }

    val recordAudioPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startVoiceRecording()
        else Toast.makeText(context, "يلزم السماح بالميكروفون لتسجيل التعليق الصوتي", Toast.LENGTH_LONG).show()
    }

    val backupExportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportCurrentProjectBackup(uri)
    }

    val backupImportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importProjectBackup(uri)
    }

    val archiveExportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportCurrentProjectArchive(uri)
    }

    val archiveImportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importProjectArchive(uri)
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }
                    ?: error("تعذر فتح ملف الترجمة")
            }.onSuccess(viewModel::importSrtSubtitles)
             .onFailure { Toast.makeText(context, "تعذر قراءة ملف SRT", Toast.LENGTH_LONG).show() }
        }
    }

    Scaffold(
        containerColor = StudioBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        val currentProject = project
        if (currentProject == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricCyan)
            }
            return@Scaffold
        }

        val selectedClip = currentProject.timeline.mainClips.firstOrNull { it.id == selectedClipId }
            ?: currentProject.timeline.mainClips.firstOrNull()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Pro Editor App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            viewModel.pausePlayback()
                            onNavigateBack()
                        },
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = StudioTextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentProject.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isOnline) "AI متصل" else "وضع أوفلاين",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) ElectricCyan else EmeraldReady
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = viewModel.canUndo()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "تراجع",
                            tint = if (viewModel.canUndo()) StudioTextPrimary else StudioTextSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = viewModel.canRedo()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "إعادة",
                            tint = if (viewModel.canRedo()) StudioTextPrimary else StudioTextSecondary.copy(alpha = 0.35f)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = { showExportSheet = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = StudioVoid
                        ),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("editor_export_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.cd_export), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تصدير", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Video Preview Monitor
            VideoPreviewMonitor(
                project = currentProject,
                playheadMs = playheadMs,
                isPlaying = isPlaying,
                selectedTextId = selectedTextId,
                onSelectText = { viewModel.selectTextOverlay(it) },
                onDragText = { id, x, y -> viewModel.updateTextPosition(id, x, y) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.38f)
            )

            // Multi-Track Timeline
            MultiTrackTimeline(
                project = currentProject,
                playheadMs = playheadMs,
                isPlaying = isPlaying,
                timelineZoom = timelineZoom,
                selectedClipId = selectedClip?.id,
                selectedTextId = selectedTextId,
                selectedAudioId = selectedAudioId,
                onTogglePlay = { viewModel.togglePlayback() },
                onStopPlayback = { viewModel.stopPlayback() },
                onSplitAtPlayhead = { viewModel.splitAtPlayhead() },
                onMoveAudioClip = { id, start -> viewModel.moveAudioClip(id, start) },
                onMoveOverlayClip = { id, start -> viewModel.moveOverlayClip(id, start) },
                onSeekMs = { viewModel.seekTo(it) },
                onZoomChange = { viewModel.setTimelineZoom(it) },
                onSelectClip = { viewModel.selectClip(it) },
                onSelectText = { viewModel.selectTextOverlay(it) },
                onSelectAudio = { viewModel.selectAudioClip(it) },
                onAddMainClip = {
                    mainMediaPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                onMoveMainClip = { from, to -> viewModel.moveMainClip(from, to) }
            )

            // Compact tool launcher: each category opens in its own focused window.
            Column(
                modifier = Modifier.fillMaxWidth().background(StudioSurface).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(EditorPanelTab.TIMELINE, EditorPanelTab.COLOR, EditorPanelTab.TEXT_CANVA, EditorPanelTab.AUDIO, EditorPanelTab.AI_TOOLS).forEach { tab ->
                        FilterChip(selected = activeTab == tab, onClick = { viewModel.selectTab(tab); showToolsSheet = true }, label = { Text(tab.arabicTitle, maxLines = 1) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { showToolsSheet = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioVoid)) { Text("فتح نافذة الأدوات", fontWeight = FontWeight.Bold) }
                    Button(onClick = { val muteOriginal = currentProject.timeline.mainClips.any { !it.isMuted }; viewModel.setAllVideoAudioMuted(muteOriginal) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceBright, contentColor = StudioTextPrimary)) {
                        Text(if (currentProject.timeline.mainClips.any { !it.isMuted }) "كتم صوت الفيديو" else "تشغيل الصوت الأصلي", maxLines = 1)
                    }
                }
            }
            if (showToolsSheet) {
                ModalBottomSheet(onDismissRequest = { showToolsSheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = StudioBackground, contentColor = StudioTextPrimary) {
                    Column(modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp).padding(bottom = 18.dp)) {
                        Text(text = "نافذة " + activeTab.arabicTitle, style = MaterialTheme.typography.titleLarge, color = ElectricCyan, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { backupExportPicker.launch("${currentProject.title.replace(Regex("[^A-Za-z0-9_-]"), "_")}.asya.json") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceBright, contentColor = ElectricCyan)
                            ) { Text("نسخ احتياطي للمشروع") }
                            Button(
                                onClick = { backupImportPicker.launch(arrayOf("application/json", "text/json", "*/*")) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceBright, contentColor = ElectricCyan)
                            ) { Text("استعادة مشروع") }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { archiveExportPicker.launch("${currentProject.title.replace(Regex("[^A-Za-z0-9_-]"), "_")}.asya.zip") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceBright, contentColor = ElectricCyan)
                            ) { Text("حزمة كاملة مع الوسائط") }
                            Button(
                                onClick = { archiveImportPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceBright, contentColor = ElectricCyan)
                            ) { Text("استعادة حزمة كاملة") }
                        }
                        if (activeTab == EditorPanelTab.TEXT_CANVA) {
                            Button(
                                onClick = { subtitlePicker.launch(arrayOf("application/x-subrip", "text/plain", "*/*")) },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceBright, contentColor = ElectricCyan)
                            ) {
                                Text("استيراد ترجمة SRT من الجهاز")
                            }
                        }
                        EditorToolDeck(
                            activeTab = activeTab, project = currentProject, selectedClip = selectedClip, isOnline = isOnline, aiTaskState = aiTaskState,
                            onSelectTab = { viewModel.selectTab(it) },
                            onImportMainMedia = { mainMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                            onImportPipMedia = { pipMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                            onArrangeVideoOverlays = { viewModel.setVideoCompositionLayout(it) },
                            onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                            onSplitClip = { viewModel.splitSelectedClipAtPlayhead() },
                            onTrimClip = { start, end -> viewModel.trimSelectedClip(start, end) },
                            onSpeedChange = { viewModel.updateSelectedClipSpeed(it) }, onRotate90 = { viewModel.rotateSelectedClip90() },
                            onToggleMuteClip = { viewModel.toggleSelectedClipMute() }, onSetTransition = { viewModel.setSelectedClipTransition(it) },
                            onMoveClip = { viewModel.moveSelectedClip(it) }, onDuplicateClip = { viewModel.duplicateSelectedClip() }, onDeleteClip = { viewModel.deleteSelectedClip() },
                            onSetAspectRatio = { viewModel.setAspectRatio(it) }, onApplyPreset = { viewModel.applyColorPresetToSelected(it) },
                            onApplyGrade = { grade, all -> viewModel.applyColorGradeToSelected(grade, all) },
                            onAddText = { text, preset -> viewModel.addTextOverlay(text, preset) }, onDeleteText = { viewModel.deleteTextOverlay(it) },
                            onAddSticker = { label, key -> viewModel.addStickerBadge(label, key) }, onDeleteSticker = { viewModel.deleteSticker(it) },
                            onDeletePip = { viewModel.deleteOverlayPip(it) },
                            playheadMs = playheadMs,
                            onUpdatePipTransform = { id, x, y, scale, opacity -> viewModel.updateOverlayTransform(id, x, y, scale, opacity) },
                            onAddPipKeyframe = { id, time -> viewModel.addOverlayKeyframe(id, time) },
                            onAudioVolumeChange = { id, vol -> viewModel.updateAudioVolume(id, vol) },
                            onAudioTrimAndFadesChange = { id, start, end, fadeIn, fadeOut -> viewModel.updateAudioTrimAndFades(id, start, end, fadeIn, fadeOut) },
                            isRecordingAudio = isRecordingAudio,
                            onToggleVoiceRecording = {
                                if (isRecordingAudio) {
                                    viewModel.stopVoiceRecording()
                                } else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    viewModel.startVoiceRecording()
                                } else {
                                    recordAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onToggleAudioMute = { viewModel.toggleAudioMute(it) }, onDeleteAudio = { viewModel.deleteAudioClip(it) },
                            onRequestAiColor = { prompt, analyze -> viewModel.requestAiColorSuggestion(prompt, analyze) },
                            onRequestAiCaptions = { topic -> viewModel.requestAiCaptions(topic) }, onApplyAiCaptions = { lines -> viewModel.applyAiCaptionsToTimeline(lines) },
                            onDismissAiResult = { viewModel.dismissAiResult() }, modifier = Modifier.fillMaxWidth().heightIn(min = 400.dp, max = 580.dp)
                        )
                    }
                }
            }
        }
    }

    if (showExportSheet) {
        ExportBottomSheet(
            initialSettings = defaultSettings,
            exportState = exportState,
            onStartExport = { viewModel.startExport(it) },
            onCancelExport = { viewModel.cancelExport() },
            onShareExport = { path ->
                runCatching {
                    val intent = AsyaMediaEngine.buildShareIntent(context, path)
                    context.startActivity(android.content.Intent.createChooser(intent, "مشاركة الفيديو"))
                }.onFailure {
                    Toast.makeText(context, "تعذر فتح قائمة المشاركة", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = {
                viewModel.resetExportState()
                showExportSheet = false
            }
        )
    }
}
