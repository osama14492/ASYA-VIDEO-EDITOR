package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NetworkMonitor
import com.example.data.local.AsyaDatabase
import com.example.data.local.StudioPreferencesRepository
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ExportSettings
import com.example.data.model.StudioTemplate
import com.example.data.model.StudioTemplates
import com.example.data.repository.ProjectModel
import com.example.data.repository.ProjectRepository
import com.example.media.MediaMetadataHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudioHomeViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AsyaDatabase.getInstance(application)
    private val repository = ProjectRepository(db.projectDao(), application)
    private val prefsRepo = StudioPreferencesRepository(application)
    private val networkMonitor = NetworkMonitor(application)

    val projects: StateFlow<List<ProjectModel>> = repository.observeAllProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exportSettings: StateFlow<ExportSettings> = prefsRepo.exportSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExportSettings())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _isCreating = MutableStateFlow(false)
    val isCreating: StateFlow<Boolean> = _isCreating.asStateFlow()

    init {
        viewModelScope.launch {
            val alreadySeeded = prefsRepo.hasSeededStarter.first()
            if (!alreadySeeded) {
                val existing = repository.observeAllProjects().first()
                if (existing.isEmpty()) {
                    StudioTemplates.all.take(2).forEach { tpl ->
                        repository.createFromTemplate(tpl)
                    }
                }
                prefsRepo.markStarterSeeded()
            }
        }
    }

    fun createNewProject(
        title: String,
        aspectRatio: AspectRatioPreset,
        initialMediaUri: Uri? = null,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isCreating.value = true
            try {
                val initialClip = initialMediaUri?.let {
                    MediaMetadataHelper.buildVideoOrImageClip(getApplication(), it)
                }
                val settings = exportSettings.value
                val project = repository.createBlankProject(
                    title = title,
                    aspectRatio = aspectRatio,
                    fps = settings.fps,
                    resolutionLabel = settings.resolutionLabel,
                    initialClip = initialClip
                )
                onCreated(project.id)
            } finally {
                _isCreating.value = false
            }
        }
    }

    fun createProjectFromTemplate(
        template: StudioTemplate,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isCreating.value = true
            try {
                val project = repository.createFromTemplate(template)
                onCreated(project.id)
            } finally {
                _isCreating.value = false
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
        }
    }

    fun updateDefaultExportSettings(resolutionLabel: String, fps: Int, useHevc: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateExportSettings(resolutionLabel, fps, useHevc)
        }
    }

    override fun onCleared() {
        networkMonitor.unregister()
        super.onCleared()
    }
}
