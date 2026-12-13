package com.example.data.repository

import android.content.Context
import android.net.Uri
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Portable project archive containing project metadata and referenced source media. */
class ProjectArchiveRepository(
    private val context: Context,
    private val projects: ProjectRepository
) {
    @Serializable
    private data class ArchiveManifest(
        val format: String = "ASYA_PROJECT_ARCHIVE",
        val schemaVersion: Int = 1,
        val project: ProjectModel,
        val media: Map<String, String>
    )

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun export(projectId: String, destination: Uri) {
        val project = projects.getProject(projectId) ?: error("Project not found")
        val references = linkedSetOf<String>()
        project.timeline.mainClips.forEach { references += it.uriString }
        project.timeline.overlayClips.forEach { references += it.uriString }
        project.timeline.audioClips.forEach { references += it.uriString }
        project.timeline.mainClips.flatMap { it.thumbnailPaths }.forEach { references += it }
        project.thumbnailPath?.let { references += it }

        val archiveMap = linkedMapOf<String, String>()
        val output = context.contentResolver.openOutputStream(destination, "wt")
            ?: error("Cannot open archive destination")
        ZipOutputStream(output.buffered()).use { zip ->
            references.forEachIndexed { index, source ->
                val name = "media/${index}_${safeName(source)}"
                val input = openReference(source) ?: error("Cannot read referenced media: $source")
                input.use { stream ->
                    zip.putNextEntry(ZipEntry(name))
                    stream.copyTo(zip)
                    zip.closeEntry()
                    archiveMap[source] = name
                }
            }
            val manifest = ArchiveManifest(project = project, media = archiveMap)
            zip.putNextEntry(ZipEntry("project.json"))
            zip.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }

    suspend fun import(source: Uri): ProjectModel {
        val importId = UUID.randomUUID().toString()
        val root = File(context.filesDir, "project_archives/$importId").apply { mkdirs() }
        var manifest: ArchiveManifest? = null
        var totalBytes = 0L
        try {
            val input = context.contentResolver.openInputStream(source) ?: error("Cannot open archive")
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    require(!entry.isDirectory) { "Unexpected directory entry" }
                    require(entry.name == "project.json" ||
                        (entry.name.startsWith("media/") && !entry.name.contains("..") && !entry.name.startsWith("/"))) {
                        "Invalid archive entry"
                    }
                    if (entry.name == "project.json") {
                        val bytes = zip.readBounded(MAX_MANIFEST_BYTES)
                        manifest = json.decodeFromString<ArchiveManifest>(bytes.toString(Charsets.UTF_8))
                    } else {
                        val target = File(root, entry.name.removePrefix("media/"))
                        target.parentFile?.mkdirs()
                        target.outputStream().buffered().use { out ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val count = zip.read(buffer)
                                if (count < 0) break
                                totalBytes += count
                                require(totalBytes <= MAX_MEDIA_BYTES) { "Archive media exceeds 2 GB" }
                                out.write(buffer, 0, count)
                            }
                        }
                    }
                    zip.closeEntry()
                }
            }
            val data = manifest ?: error("Project manifest is missing")
            require(data.format == "ASYA_PROJECT_ARCHIVE" && data.schemaVersion == 1) {
                "Unsupported project archive"
            }
            val restored = data.media.mapValues { (_, path) ->
                require(path.startsWith("media/") && !path.contains("..")) { "Invalid media reference" }
                val file = File(root, path.removePrefix("media/"))
                require(file.canonicalPath.startsWith(root.canonicalPath + File.separator) && file.isFile) {
                    "Archive media file is missing"
                }
                Uri.fromFile(file).toString()
            }
            fun remap(value: String): String = restored[value] ?: value
            fun remapPath(value: String): String {
                val restoredUri = restored[value] ?: return value
                return Uri.parse(restoredUri).path ?: value
            }
            val old = data.project
            val timeline = old.timeline.copy(
                mainClips = old.timeline.mainClips.map { clip ->
                    clip.copy(uriString = remap(clip.uriString), thumbnailPaths = clip.thumbnailPaths.map(::remapPath))
                },
                overlayClips = old.timeline.overlayClips.map { it.copy(uriString = remap(it.uriString)) },
                audioClips = old.timeline.audioClips.map { it.copy(uriString = remap(it.uriString)) }
            )
            val imported = old.copy(
                id = UUID.randomUUID().toString(),
                title = old.title.take(120).ifBlank { "مشروع مستورد" },
                timeline = timeline,
                thumbnailPath = old.thumbnailPath?.let(::remapPath),
                lastExportPath = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            projects.saveProject(imported)
            return imported
        } catch (error: Throwable) {
            root.deleteRecursively()
            throw error
        }
    }

    private fun java.util.zip.ZipInputStream.readBounded(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            require(total <= limit) { "Project manifest is too large" }
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }

    private fun openReference(reference: String) = runCatching {
        val uri = Uri.parse(reference)
        if (uri.scheme == "content" || uri.scheme == "android.resource" || uri.scheme == "file") {
            context.contentResolver.openInputStream(uri)
        } else {
            val file = File(reference)
            if (file.isFile) FileInputStream(file) else null
        }
    }.getOrNull()

    private fun safeName(source: String): String {
        val raw = Uri.parse(source).lastPathSegment ?: File(source).name
        return raw.replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(80).ifBlank { "asset.bin" }
    }

    private companion object {
        const val MAX_MEDIA_BYTES = 2L * 1024L * 1024L * 1024L
        const val MAX_MANIFEST_BYTES = 20 * 1024 * 1024
    }
}
