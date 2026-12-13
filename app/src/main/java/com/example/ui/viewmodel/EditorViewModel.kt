package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.media.MediaRecorder
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Transformer
import com.example.ai.AiCaptionLine
import com.example.ai.AiColorSuggestion
import com.example.ai.AsyaAiRepository
import com.example.core.NetworkMonitor
import com.example.core.TimelineEditingMath
import com.example.data.local.AsyaDatabase
import com.example.data.local.StudioPreferencesRepository
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioTrackClip
import com.example.data.model.ColorGradeConfig
import com.example.data.model.ColorPresets
import com.example.data.model.ExportSettings
import com.example.data.model.OverlayClip
import com.example.data.model.OverlayKeyframe
import com.example.data.model.StickerOverlayClip
import com.example.data.model.TextOverlayClip
import com.example.data.model.TextStylePreset
import com.example.data.model.TransitionType
import com.example.data.model.ClipMediaType
import com.example.data.model.VideoClip
import com.example.data.model.VideoCompositionLayout
import com.example.data.repository.ProjectModel
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ProjectArchiveRepository
import com.example.media.AsyaMediaEngine
import com.example.media.ExportProgressState
import com.example.media.MediaMetadataHelper
import com.example.media.SrtSubtitleParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.io.File

enum class EditorPanelTab(val arabicTitle: String) {
    TIMELINE("التايم لاين"),
    COLOR("الألوان LUT"),
    TEXT_CANVA("نصوص وكانفا"),
    AUDIO("الصوت"),
    AI_TOOLS("ذكاء اصطناعي")
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data object Loading : AiTaskState
    data class ColorReady(val suggestion: AiColorSuggestion) : AiTaskState
    data class CaptionsReady(val lines: List<AiCaptionLine>) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

@UnstableApi
class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AsyaDatabase.getInstance(application)
    private val repository = ProjectRepository(db.projectDao(), application)
    private val archiveRepository = ProjectArchiveRepository(application, repository)
    private val prefsRepo = StudioPreferencesRepository(application)
    private val aiRepository = AsyaAiRepository()
    private val networkMonitor = NetworkMonitor(application)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    val defaultExportSettings: StateFlow<ExportSettings> = prefsRepo.exportSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExportSettings())

    private val _project = MutableStateFlow<ProjectModel?>(null)
    val project: StateFlow<ProjectModel?> = _project.asStateFlow()

    private val _activeTab = MutableStateFlow(EditorPanelTab.TIMELINE)
    val activeTab: StateFlow<EditorPanelTab> = _activeTab.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _selectedTextId = MutableStateFlow<String?>(null)
    val selectedTextId: StateFlow<String?> = _selectedTextId.asStateFlow()

    private val _selectedAudioId = MutableStateFlow<String?>(null)
    val selectedAudioId: StateFlow<String?> = _selectedAudioId.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _timelineZoom = MutableStateFlow(1.0f)
    val timelineZoom: StateFlow<Float> = _timelineZoom.asStateFlow()

    private val _exportState = MutableStateFlow<ExportProgressState>(ExportProgressState.Idle)
    val exportState: StateFlow<ExportProgressState> = _exportState.asStateFlow()

    private val _aiTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiTaskState: StateFlow<AiTaskState> = _aiTaskState.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val projectSaveMutex = Mutex()
    private val undoStack = ArrayDeque<ProjectModel>()
    private val redoStack = ArrayDeque<ProjectModel>()
    private var activeTransformer: Transformer? = null
    private var audioRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private val _isRecordingAudio = MutableStateFlow(false)
    val isRecordingAudio: StateFlow<Boolean> = _isRecordingAudio.asStateFlow()

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()


    fun exportCurrentProjectBackup(destination: Uri) {
        val projectId = _project.value?.id ?: run {
            _statusToast.value = "لا يوجد مشروع مفتوح لتصديره"
            return
        }
        viewModelScope.launch {
            runCatching { repository.exportProjectBackup(projectId, destination) }
                .onSuccess { _statusToast.value = "تم حفظ نسخة بيانات المشروع" }
                .onFailure { _statusToast.value = "فشل حفظ النسخة: ${it.message ?: "خطأ غير معروف"}" }
        }
    }

    fun exportCurrentProjectArchive(destination: Uri) {
        val projectId = _project.value?.id ?: run {
            _statusToast.value = "لا يوجد مشروع مفتوح لتصديره"
            return
        }
        viewModelScope.launch {
            runCatching { archiveRepository.export(projectId, destination) }
                .onSuccess { _statusToast.value = "تم إنشاء حزمة المشروع مع ملفات الوسائط" }
                .onFailure { _statusToast.value = "فشل إنشاء الحزمة: ${it.message ?: "خطأ غير معروف"}" }
        }
    }

    fun importProjectArchive(source: Uri) {
        viewModelScope.launch {
            runCatching { archiveRepository.import(source) }
                .onSuccess { imported ->
                    _project.value = imported
                    _selectedClipId.value = imported.timeline.mainClips.firstOrNull()?.id
                    _selectedTextId.value = null
                    _selectedAudioId.value = null
                    _playheadMs.value = 0L
                    undoStack.clear()
                    redoStack.clear()
                    _statusToast.value = "تم استيراد المشروع ونسخ ملفاته إلى مساحة التطبيق"
                }
                .onFailure { _statusToast.value = "تعذر استيراد الحزمة: ${it.message ?: "ملف غير صالح"}" }
        }
    }

    fun importProjectBackup(source: Uri) {
        viewModelScope.launch {
            runCatching { repository.importProjectBackup(source) }
                .onSuccess { imported ->
                    _project.value = imported
                    _selectedClipId.value = imported.timeline.mainClips.firstOrNull()?.id
                    _selectedTextId.value = null
                    _selectedAudioId.value = null
                    _playheadMs.value = 0L
                    undoStack.clear()
                    redoStack.clear()
                    _statusToast.value = "تم استيراد المشروع. قد تحتاج لإعادة ربط ملفات الوسائط على جهاز آخر."
                }
                .onFailure { _statusToast.value = "تعذر استيراد النسخة: ${it.message ?: "ملف غير صالح"}" }
        }
    }

    fun loadProject(projectId: String) {
        viewModelScope.launch {
            val loaded = repository.getProject(projectId)
            _project.value = loaded
            if (loaded != null && _selectedClipId.value == null) {
                _selectedClipId.value = loaded.timeline.mainClips.firstOrNull()?.id
            }
        }
    }

    fun selectTab(tab: EditorPanelTab) {
        _activeTab.value = tab
    }

    fun selectClip(clipId: String?) {
        _selectedClipId.value = clipId
        if (clipId != null) {
            _selectedTextId.value = null
            _selectedAudioId.value = null
        }
    }

    fun selectTextOverlay(textId: String?) {
        _selectedTextId.value = textId
        if (textId != null) _activeTab.value = EditorPanelTab.TEXT_CANVA
    }

    fun selectAudioClip(audioId: String?) {
        _selectedAudioId.value = audioId
        if (audioId != null) _activeTab.value = EditorPanelTab.AUDIO
    }

    fun setTimelineZoom(zoom: Float) {
        _timelineZoom.value = zoom.coerceIn(0.6f, 2.5f)
    }

    fun seekTo(ms: Long) {
        val total = _project.value?.totalDurationMs?.coerceAtLeast(0L) ?: 0L
        _playheadMs.value = ms.coerceIn(0L, total)
    }

    fun togglePlayback() {
        val total = _project.value?.totalDurationMs ?: 0L
        if (total <= 0L) {
            _isPlaying.value = false
            return
        }
        val next = !_isPlaying.value
        _isPlaying.value = next
        if (next) {
            if (_playheadMs.value >= total) _playheadMs.value = 0L
            viewModelScope.launch {
                while (_isPlaying.value) {
                    delay(40L)
                    val maxDur = _project.value?.totalDurationMs ?: 0L
                    val nextPos = _playheadMs.value + 40L
                    if (nextPos >= maxDur) {
                        _playheadMs.value = maxDur
                        _isPlaying.value = false
                    } else {
                        _playheadMs.value = nextPos
                    }
                }
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
    }

    fun stopPlayback() {
        _isPlaying.value = false
        _playheadMs.value = 0L
    }

    fun splitAtPlayhead() {
        if (_selectedAudioId.value != null) splitSelectedAudioAtPlayhead()
        else splitSelectedClipAtPlayhead()
    }

    fun splitSelectedAudioAtPlayhead() {
        val audioId = _selectedAudioId.value ?: run {
            _statusToast.value = "حدد مقطعاً صوتياً أولاً"
            return
        }
        val audio = _project.value?.timeline?.audioClips?.firstOrNull { it.id == audioId } ?: return
        val offset = _playheadMs.value - audio.startOffsetMs
        val splitSourceMs = audio.trimStartMs + offset
        if (offset < 250L || audio.effectiveDurationMs - offset < 250L ||
            splitSourceMs <= audio.trimStartMs || splitSourceMs >= audio.trimEndMs) {
            _statusToast.value = "ضع مؤشر التشغيل داخل المقطع الصوتي بعيداً عن الحواف"
            return
        }
        val first = audio.copy(trimEndMs = splitSourceMs, fadeOutMs = audio.fadeOutMs.coerceAtMost(offset))
        val second = audio.copy(
            id = UUID.randomUUID().toString(),
            startOffsetMs = _playheadMs.value,
            trimStartMs = splitSourceMs,
            fadeInMs = audio.fadeInMs.coerceAtMost(audio.effectiveDurationMs - offset)
        )
        mutateProject { project ->
            val list = project.timeline.audioClips.toMutableList()
            val index = list.indexOfFirst { it.id == audioId }
            if (index < 0) project else {
                list[index] = first
                list.add(index + 1, second)
                project.copy(timeline = project.timeline.copy(audioClips = list))
            }
        }
        _selectedAudioId.value = second.id
        _statusToast.value = "تم تقسيم المقطع الصوتي عند مؤشر التشغيل"
    }

    fun moveAudioClip(audioId: String, newStartMs: Long) {
        mutateProject { project ->
            project.copy(timeline = project.timeline.copy(audioClips = project.timeline.audioClips.map { audio ->
                if (audio.id == audioId) audio.copy(startOffsetMs = newStartMs.coerceIn(0L, 24L * 60L * 60L * 1000L)) else audio
            }))
        }
    }

    fun moveOverlayClip(overlayId: String, newStartMs: Long) {
        mutateProject { project ->
            project.copy(timeline = project.timeline.copy(overlayClips = project.timeline.overlayClips.map { overlay ->
                if (overlay.id == overlayId) overlay.copy(startMs = newStartMs.coerceAtLeast(0L)) else overlay
            }))
        }
    }

    fun clearToast() {
        _statusToast.value = null
    }

    private fun mutateProject(recordUndo: Boolean = true, transform: (ProjectModel) -> ProjectModel) {
        val current = _project.value ?: return
        if (recordUndo) {
            if (undoStack.size >= 25) undoStack.removeFirst()
            undoStack.addLast(current)
            redoStack.clear()
        }
        val updatedRaw = transform(current)
        val updated = updatedRaw.copy(
            totalDurationMs = updatedRaw.timeline.totalTimelineDurationMs,
            updatedAt = System.currentTimeMillis()
        )
        _project.value = updated
        scheduleProjectSave()
    }

    private fun scheduleProjectSave() {
        viewModelScope.launch {
            projectSaveMutex.withLock {
                _project.value?.let { repository.saveProject(it) }
            }
        }
    }

    fun undo() {
        val current = _project.value ?: return
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(current)
        _project.value = prev
        scheduleProjectSave()
    }

    fun redo() {
        val current = _project.value ?: return
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(current)
        _project.value = next
        scheduleProjectSave()
    }

    // --- OFFLINE MEDIA IMPORT & MULTI-TRACK TIMELINE ACTIONS ---

    fun importMainMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val newClips = uris.map { uri ->
                MediaMetadataHelper.buildVideoOrImageClip(getApplication(), uri)
            }
            mutateProject { proj ->
                proj.copy(
                    timeline = proj.timeline.copy(
                        mainClips = proj.timeline.mainClips + newClips
                    )
                )
            }
            _selectedClipId.value = newClips.lastOrNull()?.id
            _statusToast.value = "تمت إضافة ${newClips.size} مقطع إلى المسار الرئيسي V1"
        }
    }

    fun importOverlayPipMedia(uri: Uri) = importOverlayPipMedia(listOf(uri))

    fun importOverlayPipMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val startAt = _playheadMs.value
            val candidates = uris.map { uri ->
                MediaMetadataHelper.buildOverlayClip(context = getApplication(), uri = uri, startMs = startAt)
            }
            val currentVideoCount = _project.value?.timeline?.overlayClips
                ?.count { it.mediaType == ClipMediaType.VIDEO } ?: 0
            var acceptedVideoCount = 0
            val accepted = candidates.filter { overlay ->
                if (overlay.mediaType != ClipMediaType.VIDEO) true
                else if (currentVideoCount + acceptedVideoCount < MAX_VIDEO_OVERLAYS) {
                    acceptedVideoCount += 1
                    true
                } else false
            }
            if (accepted.isEmpty()) {
                _statusToast.value = "وصلت للحد الأقصى: $MAX_VIDEO_OVERLAYS فيديوهات إضافية"
                return@launch
            }
            mutateProject { proj ->
                proj.copy(timeline = proj.timeline.copy(overlayClips = proj.timeline.overlayClips + accepted))
            }
            val rejected = candidates.size - accepted.size
            _statusToast.value = buildString {
                append("تمت إضافة ${accepted.size} طبقة جديدة")
                if (rejected > 0) append("، وتم تجاهل $rejected لتجاوز حد الفيديوهات الإضافية")
            }
        }
    }

    fun setVideoCompositionLayout(layout: VideoCompositionLayout) {
        mutateProject { project ->
            project.copy(timeline = project.timeline.copy(videoCompositionLayout = layout))
        }
        _statusToast.value = when (layout) {
            VideoCompositionLayout.FREE -> "تم الرجوع إلى ترتيب الطبقات الحر"
            VideoCompositionLayout.SIDE_BY_SIDE -> "تم ترتيب الفيديوهات جنب بعض"
            VideoCompositionLayout.GRID -> "تم ترتيب الفيديوهات في شبكة"
        }
    }

    fun startVoiceRecording() {
        if (_isRecordingAudio.value) return
        val outputDir = File(getApplication<Application>().filesDir, "voiceovers").apply { mkdirs() }
        val output = File(outputDir, "voiceover_${System.currentTimeMillis()}.m4a")
        val recorder = MediaRecorder()
        try {
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(output.absolutePath)
                prepare()
                start()
            }
            audioRecorder = recorder
            recordingFile = output
            _isRecordingAudio.value = true
            _statusToast.value = "بدأ تسجيل التعليق الصوتي"
        } catch (error: Exception) {
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
            output.delete()
            audioRecorder = null
            recordingFile = null
            _statusToast.value = "تعذر بدء التسجيل: ${error.localizedMessage ?: "خطأ غير معروف"}"
        }
    }

    fun stopVoiceRecording() {
        val recorder = audioRecorder ?: return
        val output = recordingFile
        audioRecorder = null
        recordingFile = null
        _isRecordingAudio.value = false
        val stopped = runCatching { recorder.stop() }.isSuccess
        runCatching { recorder.reset() }
        runCatching { recorder.release() }
        if (stopped && output != null && output.exists() && output.length() > 1024L) {
            importAudioTrack(Uri.fromFile(output))
            _statusToast.value = "تم حفظ التسجيل وإضافته إلى مسار الصوت A1"
        } else {
            output?.delete()
            _statusToast.value = "التسجيل قصير جداً أو لم يلتقط صوتاً"
        }
    }

    fun importAudioTrack(uri: Uri) {
        viewModelScope.launch {
            val audioClip = MediaMetadataHelper.buildAudioTrackClip(
                context = getApplication(),
                uri = uri,
                startOffsetMs = _playheadMs.value
            )
            mutateProject { proj ->
                proj.copy(
                    timeline = proj.timeline.copy(
                        audioClips = proj.timeline.audioClips + audioClip
                    )
                )
            }
            _selectedAudioId.value = audioClip.id
            _statusToast.value = "تمت إضافة المسار الصوتي A1"
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val proj = _project.value ?: return
        val clips = proj.timeline.mainClips
        if (clips.isEmpty()) return

        val targetIndex = TimelineEditingMath.findClipIndexAtPosition(
            durationsMs = clips.map { it.effectiveDurationMs },
            positionMs = _playheadMs.value
        )
        if (targetIndex == -1) {
            _statusToast.value = "حرّك مؤشر التشغيل فوق المقطع للقص"
            return
        }
        val cursor = clips.take(targetIndex).sumOf { it.effectiveDurationMs }
        val offsetInsideClip = _playheadMs.value - cursor
        val target = clips[targetIndex]
        val sourceSplitOffset = (offsetInsideClip * target.speed).toLong()
        val splitPointSourceMs = target.trimStartMs + sourceSplitOffset

        if (splitPointSourceMs - target.trimStartMs < 350L || target.trimEndMs - splitPointSourceMs < 350L) {
            _statusToast.value = "المقطع قصير جداً عند موضع المؤشر"
            return
        }

        val firstHalf = target.copy(
            trimEndMs = splitPointSourceMs
        )
        val secondHalf = target.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = splitPointSourceMs
        )

        mutateProject { p ->
            val updatedList = p.timeline.mainClips.toMutableList().apply {
                removeAt(targetIndex)
                add(targetIndex, firstHalf)
                add(targetIndex + 1, secondHalf)
            }
            p.copy(timeline = p.timeline.copy(mainClips = updatedList))
        }
        _selectedClipId.value = secondHalf.id
        _statusToast.value = "تم قص المقطع إلى جزأين"
    }

    fun trimSelectedClip(trimStartMs: Long, trimEndMs: Long) {
        val clipId = _selectedClipId.value ?: return
        mutateProject(recordUndo = false) { proj ->
            val updated = proj.timeline.mainClips.map { clip ->
                if (clip.id == clipId) {
                    val safeStart = trimStartMs.coerceIn(0L, clip.sourceDurationMs - 300L)
                    val safeEnd = trimEndMs.coerceIn(safeStart + 300L, clip.sourceDurationMs)
                    clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
                } else clip
            }
            proj.copy(timeline = proj.timeline.copy(mainClips = updated))
        }
    }

    fun updateSelectedClipSpeed(speed: Float) {
        val clipId = _selectedClipId.value ?: return
        mutateProject { proj ->
            val updated = proj.timeline.mainClips.map { clip ->
                if (clip.id == clipId) clip.copy(speed = speed.coerceIn(0.25f, 4.0f)) else clip
            }
            proj.copy(timeline = proj.timeline.copy(mainClips = updated))
        }
    }

    fun rotateSelectedClip90() {
        val clipId = _selectedClipId.value ?: return
        mutateProject { proj ->
            val updated = proj.timeline.mainClips.map { clip ->
                if (clip.id == clipId) {
                    clip.copy(rotationDegrees = (clip.rotationDegrees + 90f) % 360f)
                } else clip
            }
            proj.copy(timeline = proj.timeline.copy(mainClips = updated))
        }
    }

    fun toggleSelectedClipMute() {
        val clipId = _selectedClipId.value ?: return
        mutateProject { proj ->
            val updated = proj.timeline.mainClips.map { clip ->
                if (clip.id == clipId) clip.copy(isMuted = !clip.isMuted) else clip
            }
            proj.copy(timeline = proj.timeline.copy(mainClips = updated))
        }
    }

    fun updateSelectedClipVolume(volume: Float) {
        val clipId = _selectedClipId.value ?: return
        mutateProject(recordUndo = false) { proj ->
            val updated = proj.timeline.mainClips.map { clip ->
                if (clip.id == clipId) clip.copy(volume = volume.coerceIn(0f, 1.5f)) else clip
            }
            proj.copy(timeline = proj.timeline.copy(mainClips = updated))
        }
    }

    fun setSelectedClipTransition(transition: TransitionType) {
        val clipId = _selectedClipId.value ?: return
        mutateProject { proj ->
            val updated = proj.timeline.mainClips.map { clip ->
                if (clip.id == clipId) clip.copy(transitionOut = transition) else clip
            }
            proj.copy(timeline = proj.timeline.copy(mainClips = updated))
        }
    }

    fun moveMainClip(fromIndex: Int, toIndex: Int) {
        val current = _project.value ?: return
        val clips = current.timeline.mainClips
        if (fromIndex !in clips.indices || toIndex !in clips.indices || fromIndex == toIndex) return
        val movingId = clips[fromIndex].id
        mutateProject { proj ->
            val reordered = proj.timeline.mainClips.toMutableList()
            val item = reordered.removeAt(fromIndex)
            reordered.add(toIndex.coerceIn(0, reordered.size), item)
            proj.copy(timeline = proj.timeline.copy(mainClips = reordered))
        }
        _selectedClipId.value = movingId
        _statusToast.value = "تم تغيير ترتيب المقطع بالسحب"
    }

    fun moveSelectedClip(direction: Int) {
        val clipId = _selectedClipId.value ?: return
        mutateProject { proj ->
            val list = proj.timeline.mainClips.toMutableList()
            val idx = list.indexOfFirst { it.id == clipId }
            val targetIdx = idx + direction
            if (idx >= 0 && targetIdx in list.indices) {
                val item = list.removeAt(idx)
                list.add(targetIdx, item)
            }
            proj.copy(timeline = proj.timeline.copy(mainClips = list))
        }
    }

    fun duplicateSelectedClip() {
        val clipId = _selectedClipId.value ?: return
        mutateProject { proj ->
            val list = proj.timeline.mainClips.toMutableList()
            val idx = list.indexOfFirst { it.id == clipId }
            if (idx >= 0) {
                val copy = list[idx].copy(id = UUID.randomUUID().toString())
                list.add(idx + 1, copy)
            }
            proj.copy(timeline = proj.timeline.copy(mainClips = list))
        }
    }

    fun deleteSelectedClip() {
        val clipId = _selectedClipId.value ?: return
        mutateProject { proj ->
            val remaining = proj.timeline.mainClips.filterNot { it.id == clipId }
            _selectedClipId.value = remaining.firstOrNull()?.id
            proj.copy(timeline = proj.timeline.copy(mainClips = remaining))
        }
    }

    // --- COLOR GRADING & LUT PRESETS ---

    fun applyColorPresetToSelected(presetId: String) {
        val preset = ColorPresets.findById(presetId).config
        applyColorGradeToSelected(preset)
    }

    fun applyColorGradeToSelected(grade: ColorGradeConfig, applyToAll: Boolean = false) {
        val clipId = _selectedClipId.value
        mutateProject(recordUndo = false) { proj ->
            if (applyToAll || clipId == null) {
                proj.copy(
                    timeline = proj.timeline.copy(
                        masterColorGrade = grade,
                        mainClips = proj.timeline.mainClips.map { it.copy(colorGrade = ColorGradeConfig()) }
                    )
                )
            } else {
                proj.copy(
                    timeline = proj.timeline.copy(
                        mainClips = proj.timeline.mainClips.map { clip ->
                            if (clip.id == clipId) clip.copy(colorGrade = grade) else clip
                        }
                    )
                )
            }
        }
    }

    fun setAspectRatio(ratio: AspectRatioPreset) {
        mutateProject { it.copy(aspectRatio = ratio) }
    }

    // --- CANVA-STYLE TEXT & STICKER GRAPHICS ---

    fun addTextOverlay(text: String, preset: TextStylePreset) {
        if (text.isBlank()) return
        val start = _playheadMs.value
        val total = (_project.value?.totalDurationMs ?: 5000L).coerceAtLeast(4000L)
        val end = (start + 3500L).coerceAtMost(maxOf(total, start + 3500L))
        val overlay = TextOverlayClip(
            text = text.trim(),
            styleId = preset.id,
            startMs = start,
            endMs = end,
            colorHex = preset.defaultTextColor,
            backgroundHex = preset.defaultBgColor
        )
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    textOverlays = proj.timeline.textOverlays + overlay
                )
            )
        }
        _selectedTextId.value = overlay.id
        _statusToast.value = "تمت إضافة النص إلى المسار T1"
    }

    fun updateTextPosition(textId: String, xNorm: Float, yNorm: Float) {
        mutateProject(recordUndo = false) { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    textOverlays = proj.timeline.textOverlays.map { item ->
                        if (item.id == textId) {
                            item.copy(
                                xNormalized = xNorm.coerceIn(0.1f, 0.9f),
                                yNormalized = yNorm.coerceIn(0.1f, 0.9f)
                            )
                        } else item
                    }
                )
            )
        }
    }

    fun deleteTextOverlay(textId: String) {
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    textOverlays = proj.timeline.textOverlays.filterNot { it.id == textId }
                )
            )
        }
        if (_selectedTextId.value == textId) _selectedTextId.value = null
    }

    fun addStickerBadge(label: String, iconKey: String) {
        val start = _playheadMs.value
        val sticker = StickerOverlayClip(
            label = label,
            iconKey = iconKey,
            startMs = start,
            endMs = start + 4000L
        )
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    stickerOverlays = proj.timeline.stickerOverlays + sticker
                )
            )
        }
        _statusToast.value = "تمت إضافة ملصق كانفا"
    }

    fun deleteSticker(stickerId: String) {
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    stickerOverlays = proj.timeline.stickerOverlays.filterNot { it.id == stickerId }
                )
            )
        }
    }

    fun updateOverlayTransform(overlayId: String, xNormalized: Float? = null, yNormalized: Float? = null, scale: Float? = null, opacity: Float? = null) {
        mutateProject(recordUndo = false) { project ->
            project.copy(timeline = project.timeline.copy(overlayClips = project.timeline.overlayClips.map { overlay ->
                if (overlay.id != overlayId) overlay else overlay.copy(
                    xNormalized = (xNormalized ?: overlay.xNormalized).coerceIn(0.05f, 0.95f),
                    yNormalized = (yNormalized ?: overlay.yNormalized).coerceIn(0.05f, 0.95f),
                    scale = (scale ?: overlay.scale).coerceIn(0.08f, 1.5f),
                    opacity = (opacity ?: overlay.opacity).coerceIn(0f, 1f)
                )
            }))
        }
    }

    fun addOverlayKeyframe(overlayId: String, absoluteTimeMs: Long) {
        val overlay = _project.value?.timeline?.overlayClips?.firstOrNull { it.id == overlayId } ?: return
        val relativeTime = (absoluteTimeMs - overlay.startMs).coerceIn(0L, overlay.durationMs)
        val frame = OverlayKeyframe(relativeTime, overlay.xNormalized, overlay.yNormalized, overlay.scale, overlay.opacity)
        mutateProject { project ->
            project.copy(timeline = project.timeline.copy(overlayClips = project.timeline.overlayClips.map { item ->
                if (item.id != overlayId) item else item.copy(keyframes = (item.keyframes.filterNot { it.timeMs == relativeTime } + frame).sortedBy { it.timeMs })
            }))
        }
        _statusToast.value = "تم حفظ نقطة حركة عند " + (relativeTime / 1000f) + " ثانية"
    }
    fun deleteOverlayPip(overlayId: String) {
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    overlayClips = proj.timeline.overlayClips.filterNot { it.id == overlayId }
                )
            )
        }
    }

    // --- AUDIO TRACK ACTIONS ---

    fun updateAudioVolume(audioId: String, volume: Float) {
        mutateProject(recordUndo = false) { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    audioClips = proj.timeline.audioClips.map { a ->
                        if (a.id == audioId) a.copy(volume = volume.coerceIn(0f, 1.5f)) else a
                    }
                )
            )
        }
    }

    fun toggleAudioMute(audioId: String) {
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    audioClips = proj.timeline.audioClips.map { a ->
                        if (a.id == audioId) a.copy(isMuted = !a.isMuted) else a
                    }
                )
            )
        }
    }

    fun updateAudioTrimAndFades(
        audioId: String,
        trimStartMs: Long? = null,
        trimEndMs: Long? = null,
        fadeInMs: Long? = null,
        fadeOutMs: Long? = null
    ) {
        mutateProject(recordUndo = false) { proj ->
            val updated = proj.timeline.audioClips.map { audio ->
                if (audio.id != audioId) audio else {
                    val minEnd = (audio.sourceDurationMs).coerceAtLeast(500L)
                    val start = (trimStartMs ?: audio.trimStartMs).coerceIn(0L, minEnd - 500L)
                    val end = (trimEndMs ?: audio.trimEndMs).coerceIn(start + 500L, minEnd)
                    val duration = end - start
                    audio.copy(
                        trimStartMs = start,
                        trimEndMs = end,
                        fadeInMs = (fadeInMs ?: audio.fadeInMs).coerceIn(0L, duration),
                        fadeOutMs = (fadeOutMs ?: audio.fadeOutMs).coerceIn(0L, duration)
                    )
                }
            }
            proj.copy(timeline = proj.timeline.copy(audioClips = updated))
        }
    }

    fun setAllVideoAudioMuted(muted: Boolean) {
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    mainClips = proj.timeline.mainClips.map { clip ->
                        if (clip.mediaType == com.example.data.model.ClipMediaType.VIDEO) {
                            clip.copy(isMuted = muted)
                        } else clip
                    }
                )
            )
        }
        _statusToast.value = if (muted) "تم كتم الصوت الأصلي لكل مقاطع الفيديو" else "تمت إعادة الصوت الأصلي لمقاطع الفيديو"
    }

    fun deleteAudioClip(audioId: String) {
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    audioClips = proj.timeline.audioClips.filterNot { it.id == audioId }
                )
            )
        }
        if (_selectedAudioId.value == audioId) _selectedAudioId.value = null
    }

    // --- ONLINE AI CREATIVE TOOLS ---

    fun requestAiColorSuggestion(moodPrompt: String, analyzeCurrentFrame: Boolean) {
        if (!isOnline.value) {
            _aiTaskState.value = AiTaskState.Error("أنت غير متصل بالإنترنت حالياً. أدوات التعديل اليدوية متاحة بدون إنترنت.")
            return
        }
        val proj = _project.value ?: return
        val selectedClip = proj.timeline.mainClips.firstOrNull { it.id == _selectedClipId.value }
            ?: proj.timeline.mainClips.firstOrNull()

        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading
            try {
                val frame = if (analyzeCurrentFrame && selectedClip != null) {
                    MediaMetadataHelper.extractFrameBitmap(
                        getApplication(),
                        selectedClip,
                        selectedClip.trimStartMs + 500L
                    )
                } else null

                val suggestion = aiRepository.suggestColorGrade(moodPrompt, frame)
                _aiTaskState.value = AiTaskState.ColorReady(suggestion)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI color suggestion timed out", e)
                _aiTaskState.value = AiTaskState.Error("انتهت مهلة الاتصال بالذكاء الاصطناعي. حاول مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI color suggestion failed", e)
                _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "تعذر تحليل الألوان.")
            }
        }
    }

    fun requestAiCaptions(topic: String) {
        if (!isOnline.value) {
            _aiTaskState.value = AiTaskState.Error("توليد النصوص بالذكاء الاصطناعي يتطلب اتصالاً بالإنترنت.")
            return
        }
        val duration = _project.value?.totalDurationMs?.coerceAtLeast(4000L) ?: 6000L
        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading
            try {
                val lines = aiRepository.generateTimedCaptions(topic, duration)
                _aiTaskState.value = AiTaskState.CaptionsReady(lines)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI captions timed out", e)
                _aiTaskState.value = AiTaskState.Error("انتهت مهلة التوليد. حاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI captions failed", e)
                _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "تعذر توليد النصوص.")
            }
        }
    }

    fun applyAiCaptionsToTimeline(lines: List<AiCaptionLine>) {
        if (lines.isEmpty()) return
        val newOverlays = lines.map { line ->
            val preset = TextStylePreset.entries.firstOrNull { it.id == line.styleId }
                ?: TextStylePreset.NEON_GLOW
            TextOverlayClip(
                text = line.text,
                styleId = preset.id,
                startMs = line.startMs,
                endMs = line.endMs,
                colorHex = preset.defaultTextColor,
                backgroundHex = preset.defaultBgColor
            )
        }
        mutateProject { proj ->
            proj.copy(
                timeline = proj.timeline.copy(
                    textOverlays = proj.timeline.textOverlays + newOverlays
                )
            )
        }
        _aiTaskState.value = AiTaskState.Idle
        _activeTab.value = EditorPanelTab.TEXT_CANVA
        _statusToast.value = "تمت إضافة ${newOverlays.size} ترجمة إلى المسار T1"
    }

    fun importSrtSubtitles(content: String) {
        val lines = runCatching { SrtSubtitleParser.parse(content) }.getOrElse {
            _statusToast.value = "ملف الترجمة غير صالح أو لا يحتوي على توقيت SRT صحيح"
            return
        }
        if (lines.isEmpty()) {
            _statusToast.value = "لم يتم العثور على ترجمات صالحة داخل الملف"
            return
        }
        applyAiCaptionsToTimeline(lines)
        _statusToast.value = "تم استيراد ${lines.size} سطر ترجمة من ملف SRT إلى T1"
    }

    fun dismissAiResult() {
        _aiTaskState.value = AiTaskState.Idle
    }

    // --- REAL MP4 VIDEO EXPORT ---

    fun startExport(settings: ExportSettings) {
        val proj = _project.value ?: return
        pausePlayback()
        viewModelScope.launch {
            AsyaMediaEngine.exportProject(
                context = getApplication(),
                project = proj,
                settings = settings,
                onTransformerCreated = { activeTransformer = it }
            ).collect { state ->
                _exportState.value = state
                if (state is ExportProgressState.Completed) {
                    mutateProject(recordUndo = false) {
                        it.copy(
                            lastExportPath = state.filePath,
                            resolutionLabel = settings.resolutionLabel,
                            fps = settings.fps
                        )
                    }
                }
            }
        }
    }

    fun cancelExport() {
        runCatching { activeTransformer?.cancel() }
        _exportState.value = ExportProgressState.Idle
    }

    fun resetExportState() {
        _exportState.value = ExportProgressState.Idle
    }

    override fun onCleared() {
        runCatching { audioRecorder?.stop() }
        runCatching { audioRecorder?.release() }
        audioRecorder = null
        recordingFile?.delete()
        recordingFile = null
        _isRecordingAudio.value = false
        networkMonitor.unregister()
        runCatching { activeTransformer?.cancel() }
        super.onCleared()
    }

    private companion object {
        const val TAG = "EditorViewModel"
        const val MAX_VIDEO_OVERLAYS = 4
    }
}
