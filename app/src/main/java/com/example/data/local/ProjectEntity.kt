package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val aspectRatioName: String,
    val fps: Int,
    val resolutionLabel: String,
    val thumbnailPath: String?,
    val timelineJson: String,
    val totalDurationMs: Long,
    val lastExportPath: String?,
    val createdAt: Long,
    val updatedAt: Long
)
