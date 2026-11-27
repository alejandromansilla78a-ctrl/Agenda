package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AgendaTask
import com.example.model.ScheduleBlock
import com.example.model.Subject
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AgendaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para acceder a tu agenda.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("La sesión activa cambió; operación cancelada.")
        }
        return uid
    }

    // --- SUBJECTS ---

    fun observeSubjects(userId: String): Flow<List<Subject>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/subjects"
        emitAll(
            db.collection("users").document(uid).collection("subjects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Subject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun saveSubject(subject: Subject): Result<Unit> {
        val isCreate = subject.id.isBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subjects"
        return try {
            val uid = requireUserId()
            val trimmedName = subject.name.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 60) {
                "El nombre de la materia debe tener entre 1 y 60 caracteres."
            }
            val code = subject.code.trim().take(20)
            val professor = subject.professor.trim().take(60)
            val room = subject.room.trim().take(40)
            val colorHex = subject.colorHex.takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#DC2626"
            val credits = subject.credits.coerceIn(0L, 30L)

            val col = db.collection("users").document(uid).collection("subjects")
            if (isCreate) {
                val docRef = col.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "code" to code,
                    "professor" to professor,
                    "room" to room,
                    "colorHex" to colorHex,
                    "credits" to credits,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(subject.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "name" to trimmedName,
                        "code" to code,
                        "professor" to professor,
                        "room" to room,
                        "colorHex" to colorHex,
                        "credits" to credits,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subjects/$subjectId"
        return try {
            val uid = requireUserId()
            require(subjectId.isNotBlank()) { "ID de materia inválido." }
            val docRef = db.collection("users").document(uid).collection("subjects").document(subjectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SCHEDULES ---

    fun observeSchedules(userId: String): Flow<List<ScheduleBlock>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/schedules"
        emitAll(
            db.collection("users").document(uid).collection("schedules")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ScheduleBlock::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<ScheduleBlock> { it.dayOfWeek }.thenBy { it.startMinutes })
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun saveScheduleBlock(block: ScheduleBlock): Result<Unit> {
        val isCreate = block.id.isBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/schedules"
        return try {
            val uid = requireUserId()
            val subjectName = block.subjectName.trim()
            require(subjectName.isNotEmpty() && subjectName.length <= 80) {
                "El nombre de la clase debe tener entre 1 y 80 caracteres."
            }
            val day = block.dayOfWeek.coerceIn(1L, 7L)
            val start = block.startMinutes.coerceIn(0L, 1439L)
            val end = block.endMinutes.coerceIn(1L, 1440L)
            require(end > start) { "La hora de fin debe ser posterior a la de inicio." }
            val room = block.room.trim().take(40)
            val subjectId = block.subjectId.trim().take(128)
            val colorHex = block.colorHex.takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#DC2626"

            val col = db.collection("users").document(uid).collection("schedules")
            if (isCreate) {
                val docRef = col.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "subjectId" to subjectId,
                    "subjectName" to subjectName,
                    "room" to room,
                    "dayOfWeek" to day,
                    "startMinutes" to start,
                    "endMinutes" to end,
                    "colorHex" to colorHex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(block.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "subjectId" to subjectId,
                        "subjectName" to subjectName,
                        "room" to room,
                        "dayOfWeek" to day,
                        "startMinutes" to start,
                        "endMinutes" to end,
                        "colorHex" to colorHex,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScheduleBlock(scheduleId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/schedules/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank()) { "ID de horario inválido." }
            val docRef = db.collection("users").document(uid).collection("schedules").document(scheduleId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- TASKS & EVENTS ---

    fun observeTasks(userId: String): Flow<List<AgendaTask>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AgendaTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<AgendaTask> { it.completed }
                            .thenBy { it.dueDate }
                            .thenBy { it.dueTime }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun saveTask(task: AgendaTask): Result<Unit> {
        val isCreate = task.id.isBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val title = task.title.trim()
            require(title.isNotEmpty() && title.length <= 120) {
                "El título debe tener entre 1 y 120 caracteres."
            }
            require(Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(task.dueDate)) {
                "Formato de fecha inválido (esperado YYYY-MM-DD)."
            }
            val dueTime = task.dueTime.trim()
            require(dueTime.isEmpty() || Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(dueTime)) {
                "Formato de hora inválido (esperado HH:mm)."
            }
            val description = task.description.trim().take(500)
            val subjectName = task.subjectName.trim().take(80)
            val category = com.example.model.TaskCategory.fromRaw(task.category).raw
            val priority = com.example.model.TaskPriority.fromRaw(task.priority).raw
            val colorHex = task.colorHex.takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#DC2626"

            val col = db.collection("users").document(uid).collection("tasks")
            if (isCreate) {
                val docRef = col.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "title" to title,
                    "description" to description,
                    "subjectName" to subjectName,
                    "category" to category,
                    "priority" to priority,
                    "dueDate" to task.dueDate,
                    "dueTime" to dueTime,
                    "colorHex" to colorHex,
                    "completed" to task.completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(task.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to title,
                        "description" to description,
                        "subjectName" to subjectName,
                        "category" to category,
                        "priority" to priority,
                        "dueDate" to task.dueDate,
                        "dueTime" to dueTime,
                        "colorHex" to colorHex,
                        "completed" to task.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "ID de tarea inválido." }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "ID de tarea inválido." }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }
}
