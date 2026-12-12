package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AsyaAiRepository
import com.example.core.NetworkMonitor
import com.example.data.local.AsyaDatabase
import com.example.data.repository.ProjectModel
import com.example.data.repository.ProjectRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DirectorUiState {
    data object Idle : DirectorUiState
    data object Loading : DirectorUiState
    data class Streaming(val text: String) : DirectorUiState
    data class Success(val text: String) : DirectorUiState
    data class Error(val message: String) : DirectorUiState
}

class AiStudioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AsyaDatabase.getInstance(application)
    private val projectRepository = ProjectRepository(db.projectDao(), application)
    private val aiRepository = AsyaAiRepository()
    private val networkMonitor = NetworkMonitor(application)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val projects: StateFlow<List<ProjectModel>> = projectRepository.observeAllProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow<DirectorUiState>(DirectorUiState.Idle)
    val uiState: StateFlow<DirectorUiState> = _uiState.asStateFlow()

    fun askDirector(prompt: String, selectedProject: ProjectModel?) {
        if (!isOnline.value) {
            _uiState.value = DirectorUiState.Error(
                "لا يوجد اتصال بالإنترنت. جميع أدوات التايم لاين والألوان والقص متاحة بدون إنترنت في تبويب الاستوديو."
            )
            return
        }
        val summary = if (selectedProject != null) {
            "العنوان: ${selectedProject.title}, المقاس: ${selectedProject.aspectRatio.label}, " +
                "عدد المقاطع: ${selectedProject.timeline.mainClips.size}, " +
                "عدد المسارات الصوتية: ${selectedProject.timeline.audioClips.size}, " +
                "المدة الإجمالية: ${selectedProject.totalDurationMs / 1000} ثانية"
        } else {
            "مشروع عام جديد قيد التخطيط"
        }

        viewModelScope.launch {
            _uiState.value = DirectorUiState.Loading
            try {
                var finalOutput = ""
                aiRepository.streamDirectorAdvice(prompt, summary).collect { partial ->
                    finalOutput = partial
                    _uiState.value = DirectorUiState.Streaming(partial)
                }
                if (finalOutput.isNotBlank()) {
                    _uiState.value = DirectorUiState.Success(finalOutput)
                } else {
                    _uiState.value = DirectorUiState.Error("لم يتم استلام استجابة من الذكاء الاصطناعي.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Director AI timed out", e)
                _uiState.value = DirectorUiState.Error("انتهت مهلة الاتصال. يرجى المحاولة مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Director AI failed", e)
                _uiState.value = DirectorUiState.Error(e.localizedMessage ?: "حدث خطأ أثناء الاتصال بالمساعد.")
            }
        }
    }

    override fun onCleared() {
        networkMonitor.unregister()
        super.onCleared()
    }

    private companion object {
        const val TAG = "AiStudioViewModel"
    }
}
