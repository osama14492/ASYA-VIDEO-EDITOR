package com.example.data.repository

import android.content.Context
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ClipMediaType
import com.example.data.model.ColorPresets
import com.example.data.model.ProjectTimelineData
import com.example.data.model.StudioTemplate
import com.example.data.model.TextOverlayClip
import com.example.data.model.TextStylePreset
import com.example.data.model.VideoClip
import com.example.media.MediaMetadataHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class ProjectModel(
    val id: String,
    val title: String,
    val aspectRatio: AspectRatioPreset,
    val fps: Int,
    val resolutionLabel: String,
    val thumbnailPath: String?,
    val timeline: ProjectTimelineData,
    val totalDurationMs: Long,
    val lastExportPath: String?,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
private data class ProjectBackupEnvelope(
    val format: String = "ASYA_PROJECT_BACKUP",
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val project: ProjectModel
)

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val appContext: Context
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeAllProjects(): Flow<List<ProjectModel>> =
        projectDao.observeAllProjects().map { list -> list.map { it.toModel() } }

    fun observeProject(projectId: String): Flow<ProjectModel?> =
        projectDao.observeProjectById(projectId).map { it?.toModel() }

    suspend fun getProject(projectId: String): ProjectModel? =
        projectDao.getProjectById(projectId)?.toModel()

    suspend fun createBlankProject(
        title: String,
        aspectRatio: AspectRatioPreset,
        fps: Int = 30,
        resolutionLabel: String = "1080p",
        initialClip: VideoClip? = null
    ): ProjectModel {
        val now = System.currentTimeMillis()
        val timeline = ProjectTimelineData(
            mainClips = listOfNotNull(initialClip)
        )
        val project = ProjectModel(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "مشروع جديد" },
            aspectRatio = aspectRatio,
            fps = fps,
            resolutionLabel = resolutionLabel,
            thumbnailPath = initialClip?.thumbnailPaths?.firstOrNull(),
            timeline = timeline,
            totalDurationMs = timeline.totalTimelineDurationMs,
            lastExportPath = null,
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsertProject(project.toEntity())
        return project
    }

    suspend fun createFromTemplate(template: StudioTemplate): ProjectModel {
        val now = System.currentTimeMillis()
        val localMediaFile = MediaMetadataHelper.materializeDrawableToFile(
            context = appContext,
            drawableResId = template.previewResId,
            fileName = "tpl_${template.id}.jpg"
        )
        val colorPreset = ColorPresets.findById(template.colorPresetId).config
        val baseClip = VideoClip(
            uriString = android.net.Uri.fromFile(localMediaFile).toString(),
            title = template.title,
            mediaType = ClipMediaType.IMAGE,
            sourceDurationMs = 6000L,
            trimStartMs = 0L,
            trimEndMs = 6000L,
            colorGrade = colorPreset,
            thumbnailPaths = listOf(localMediaFile.absolutePath)
        )
        val headlineOverlay = TextOverlayClip(
            text = template.defaultHeadline,
            styleId = TextStylePreset.NEON_GLOW.id,
            startMs = 400L,
            endMs = 4200L,
            xNormalized = 0.5f,
            yNormalized = 0.72f,
            fontSizeSp = 24f,
            colorHex = TextStylePreset.NEON_GLOW.defaultTextColor,
            backgroundHex = TextStylePreset.NEON_GLOW.defaultBgColor
        )
        val subtitleOverlay = TextOverlayClip(
            text = template.defaultSubtitle,
            styleId = TextStylePreset.MINIMAL.id,
            startMs = 1000L,
            endMs = 5200L,
            xNormalized = 0.5f,
            yNormalized = 0.84f,
            fontSizeSp = 16f,
            colorHex = 0xFFF3F6FC,
            backgroundHex = 0x88090B10
        )
        val timeline = ProjectTimelineData(
            mainClips = listOf(baseClip),
            textOverlays = listOf(headlineOverlay, subtitleOverlay),
            masterColorGrade = colorPreset
        )
        val project = ProjectModel(
            id = UUID.randomUUID().toString(),
            title = template.title,
            aspectRatio = template.aspectRatio,
            fps = 30,
            resolutionLabel = "1080p",
            thumbnailPath = localMediaFile.absolutePath,
            timeline = timeline,
            totalDurationMs = timeline.totalTimelineDurationMs,
            lastExportPath = null,
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsertProject(project.toEntity())
        return project
    }

    suspend fun saveProject(project: ProjectModel) {
        val updated = project.copy(
            totalDurationMs = project.timeline.totalTimelineDurationMs,
            thumbnailPath = project.timeline.mainClips.firstOrNull()?.thumbnailPaths?.firstOrNull()
                ?: project.thumbnailPath,
            updatedAt = System.currentTimeMillis()
        )
        projectDao.upsertProject(updated.toEntity())
    }


    /**
     * Exports project structure/settings as a portable JSON file.
     * Media files are intentionally not copied; their original URI references remain in the backup.
     */
    suspend fun exportProjectBackup(projectId: String, destination: android.net.Uri) {
        val project = getProject(projectId) ?: throw IllegalArgumentException("Project not found")
        val envelope = ProjectBackupEnvelope(exportedAt = System.currentTimeMillis(), project = project)
        val payload = json.encodeToString(envelope)
        appContext.contentResolver.openOutputStream(destination, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
            it.write(payload)
        } ?: throw java.io.IOException("Cannot open backup destination")
    }

    /**
     * Imports a validated project JSON backup under a fresh ID so an existing project is never overwritten.
     * Media URI references are preserved and may need relinking on another device.
     */
    suspend fun importProjectBackup(source: android.net.Uri): ProjectModel {
        val payload = appContext.contentResolver.openInputStream(source)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: throw java.io.IOException("Cannot open backup file")
        require(payload.length <= 20_000_000) { "Backup file is too large" }
        val envelope = json.decodeFromString<ProjectBackupEnvelope>(payload)
        require(envelope.format == "ASYA_PROJECT_BACKUP" && envelope.schemaVersion == 1) {
            "Unsupported project backup format"
        }
        val now = System.currentTimeMillis()
        val imported = envelope.project.copy(
            id = UUID.randomUUID().toString(),
            title = envelope.project.title.take(120).ifBlank { "مشروع مستورد" },
            createdAt = now,
            updatedAt = now,
            lastExportPath = null
        )
        saveProject(imported)
        return imported
    }

    suspend fun deleteProject(projectId: String) {
        projectDao.deleteProjectById(projectId)
    }

    private fun ProjectEntity.toModel(): ProjectModel {
        val parsedTimeline = runCatching {
            json.decodeFromString<ProjectTimelineData>(timelineJson)
        }.getOrDefault(ProjectTimelineData())
        val ratio = runCatching {
            AspectRatioPreset.valueOf(aspectRatioName)
        }.getOrDefault(AspectRatioPreset.PORTRAIT_9_16)
        return ProjectModel(
            id = id,
            title = title,
            aspectRatio = ratio,
            fps = fps,
            resolutionLabel = resolutionLabel,
            thumbnailPath = thumbnailPath,
            timeline = parsedTimeline,
            totalDurationMs = totalDurationMs,
            lastExportPath = lastExportPath,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun ProjectModel.toEntity(): ProjectEntity = ProjectEntity(
        id = id,
        title = title,
        aspectRatioName = aspectRatio.name,
        fps = fps,
        resolutionLabel = resolutionLabel,
        thumbnailPath = thumbnailPath,
        timelineJson = json.encodeToString(timeline),
        totalDurationMs = totalDurationMs,
        lastExportPath = lastExportPath,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
