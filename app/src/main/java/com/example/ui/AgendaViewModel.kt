package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgendaRepository
import com.example.model.AgendaTask
import com.example.model.ScheduleBlock
import com.example.model.Subject
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AgendaViewModel(
    private val repository: AgendaRepository,
    private val currentUserId: String,
    private val onSchedulesSynced: (List<ScheduleBlock>) -> Unit = {},
    private val onTasksSynced: (List<AgendaTask>) -> Unit = {}
) : ViewModel() {

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback = _feedback.asSharedFlow()

    val subjectsState: StateFlow<UiState<List<Subject>>> =
        repository.observeSubjects(currentUserId)
            .map<List<Subject>, UiState<List<Subject>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "No se pudieron cargar las materias")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val schedulesState: StateFlow<UiState<List<ScheduleBlock>>> =
        repository.observeSchedules(currentUserId)
            .onEach { onSchedulesSynced(it) }
            .map<List<ScheduleBlock>, UiState<List<ScheduleBlock>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "No se pudieron cargar los horarios")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val tasksState: StateFlow<UiState<List<AgendaTask>>> =
        repository.observeTasks(currentUserId)
            .onEach { onTasksSynced(it) }
            .map<List<AgendaTask>, UiState<List<AgendaTask>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, "No se pudieron cargar las tareas")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun saveSubject(subject: Subject, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveSubject(subject)
                .onSuccess {
                    _feedback.tryEmit(if (subject.id.isBlank()) "Materia guardada" else "Materia actualizada")
                    onComplete()
                }
                .onFailure { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Error al guardar materia")
                }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            repository.deleteSubject(subjectId)
                .onSuccess { _feedback.tryEmit("Materia eliminada") }
                .onFailure { err -> _feedback.tryEmit(err.localizedMessage ?: "Error al eliminar materia") }
        }
    }

    fun saveScheduleBlock(block: ScheduleBlock, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveScheduleBlock(block)
                .onSuccess {
                    _feedback.tryEmit(if (block.id.isBlank()) "Clase agregada al horario" else "Clase actualizada")
                    onComplete()
                }
                .onFailure { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Error al guardar clase")
                }
        }
    }

    fun deleteScheduleBlock(scheduleId: String) {
        viewModelScope.launch {
            repository.deleteScheduleBlock(scheduleId)
                .onSuccess { _feedback.tryEmit("Clase eliminada") }
                .onFailure { err -> _feedback.tryEmit(err.localizedMessage ?: "Error al eliminar clase") }
        }
    }

    fun saveTask(task: AgendaTask, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTask(task)
                .onSuccess {
                    _feedback.tryEmit(if (task.id.isBlank()) "Pendiente guardado" else "Pendiente actualizado")
                    onComplete()
                }
                .onFailure { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Error al guardar pendiente")
                }
        }
    }

    fun toggleTaskCompleted(task: AgendaTask) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task.id, !task.completed)
                .onFailure { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Error al actualizar tarea")
                }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
                .onSuccess { _feedback.tryEmit("Elemento eliminado") }
                .onFailure { err -> _feedback.tryEmit(err.localizedMessage ?: "Error al eliminar elemento") }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error", rootError)
        return UiState.Error(rootError.localizedMessage ?: fallback)
    }

    private companion object {
        const val TAG = "AgendaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
