package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val code: String = "",
    val professor: String = "",
    val room: String = "",
    val colorHex: String = "#DC2626",
    val credits: Long = 4L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduleBlock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val room: String = "",
    val dayOfWeek: Long = 1L,
    val startMinutes: Long = 480L,
    val endMinutes: Long = 570L,
    val colorHex: String = "#DC2626",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TaskCategory(val raw: String, val labelEs: String) {
    TASK("TASK", "Tarea"),
    EXAM("EXAM", "Examen"),
    PROJECT("PROJECT", "Proyecto"),
    EVENT("EVENT", "Evento");

    companion object {
        fun fromRaw(raw: String): TaskCategory =
            entries.firstOrNull { it.raw == raw } ?: TASK
    }
}

enum class TaskPriority(val raw: String, val labelEs: String) {
    HIGH("HIGH", "Alta"),
    MEDIUM("MEDIUM", "Media"),
    LOW("LOW", "Baja");

    companion object {
        fun fromRaw(raw: String): TaskPriority =
            entries.firstOrNull { it.raw == raw } ?: MEDIUM
    }
}

@Keep
@IgnoreExtraProperties
data class AgendaTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val subjectName: String = "",
    val category: String = TaskCategory.TASK.raw,
    val priority: String = TaskPriority.MEDIUM.raw,
    val dueDate: String = "",
    val dueTime: String = "",
    val colorHex: String = "#DC2626",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
