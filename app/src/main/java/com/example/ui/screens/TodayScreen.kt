package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AgendaTask
import com.example.model.ScheduleBlock
import com.example.model.UiState
import com.example.ui.components.EmptyAgendaCard
import com.example.ui.components.ScheduleBlockCard
import com.example.ui.components.TaskItemCard
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils

@Composable
fun TodayScreen(
    studentName: String?,
    schedulesState: UiState<List<ScheduleBlock>>,
    tasksState: UiState<List<AgendaTask>>,
    onToggleTask: (AgendaTask) -> Unit,
    onAddClassClick: () -> Unit,
    onAddTaskClick: () -> Unit,
    onSeeAllSchedule: () -> Unit,
    onSeeAllTasks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayDay = DateUtils.todayIsoDayOfWeek()
    val nowMinutes = DateUtils.currentMinutesOfDay()
    val todayIso = DateUtils.todayIsoDate()

    val todaySchedules = (schedulesState as? UiState.Success)?.data
        ?.filter { it.dayOfWeek.toInt() == todayDay }
        ?.sortedBy { it.startMinutes }
        ?: emptyList()

    val allTasks = (tasksState as? UiState.Success)?.data ?: emptyList()
    val pendingTasks = allTasks.filter { !it.completed }
        .sortedWith(compareBy<AgendaTask> { it.dueDate }.thenBy { it.dueTime })

    val currentOrNextClass = todaySchedules.firstOrNull { nowMinutes < it.endMinutes.toInt() }
    val dueTodayCount = pendingTasks.count { it.dueDate == todayIso }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("today_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HeroSummaryCard(
                studentName = studentName,
                todayClassesCount = todaySchedules.size,
                pendingTasksCount = pendingTasks.size,
                dueTodayCount = dueTodayCount,
                currentOrNextClass = currentOrNextClass,
                nowMinutes = nowMinutes
            )
        }

        item {
            SectionHeader(
                title = "Horarios de hoy",
                actionLabel = "Ver semana",
                onAction = onSeeAllSchedule
            )
        }

        when (schedulesState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CrimsonPrimary)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyAgendaCard(
                        icon = Icons.Rounded.Schedule,
                        title = "Error al cargar horarios",
                        subtitle = schedulesState.message
                    )
                }
            }
            is UiState.Success -> {
                if (todaySchedules.isEmpty()) {
                    item {
                        EmptyAgendaCard(
                            icon = Icons.Rounded.Schedule,
                            title = "Sin clases hoy",
                            subtitle = "Aprovecha el día para repasar o agrega tus materias del día.",
                            actionLabel = "Agregar clase",
                            onAction = onAddClassClick
                        )
                    }
                } else {
                    items(todaySchedules, key = { it.id }) { block ->
                        val isCurrent = nowMinutes in block.startMinutes.toInt() until block.endMinutes.toInt()
                        ScheduleBlockCard(
                            block = block,
                            isCurrentClass = isCurrent
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Próximos pendientes",
                actionLabel = "Ir a Agenda",
                onAction = onSeeAllTasks
            )
        }

        when (tasksState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CrimsonPrimary)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyAgendaCard(
                        icon = Icons.Rounded.AssignmentTurnedIn,
                        title = "Error al cargar pendientes",
                        subtitle = tasksState.message
                    )
                }
            }
            is UiState.Success -> {
                if (pendingTasks.isEmpty()) {
                    item {
                        EmptyAgendaCard(
                            icon = Icons.Rounded.AssignmentTurnedIn,
                            title = "Sin tareas pendientes",
                            subtitle = "Tu agenda está al día. Registra próximas entregas o exámenes.",
                            actionLabel = "Nueva tarea",
                            onAction = onAddTaskClick
                        )
                    }
                } else {
                    items(pendingTasks.take(5), key = { it.id }) { task ->
                        TaskItemCard(
                            task = task,
                            onToggleComplete = { onToggleTask(task) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    studentName: String?,
    todayClassesCount: Int,
    pendingTasksCount: Int,
    dueTodayCount: Int,
    currentOrNextClass: ScheduleBlock?,
    nowMinutes: Int
) {
    val firstName = studentName?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }
    val greeting = if (firstName != null) "Hola, $firstName" else "Tu jornada de hoy"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(CrimsonPrimary, CrimsonDark)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column {
                    Text(
                        text = DateUtils.formatTodayHeroHeader(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroStatChip(
                        value = todayClassesCount.toString(),
                        label = "Clases hoy",
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatChip(
                        value = pendingTasksCount.toString(),
                        label = "Pendientes",
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatChip(
                        value = dueTodayCount.toString(),
                        label = "Para hoy",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (currentOrNextClass != null) {
                    val isLive = nowMinutes in currentOrNextClass.startMinutes.toInt() until currentOrNextClass.endMinutes.toInt()
                    val statusLabel = if (isLive) "Clase en curso" else "Siguiente clase"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = CrimsonGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonGlow
                                )
                                Text(
                                    text = "${currentOrNextClass.subjectName} · ${DateUtils.formatMinutes(currentOrNextClass.startMinutes.toInt())} - ${DateUtils.formatMinutes(currentOrNextClass.endMinutes.toInt())}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianElevated)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(text = actionLabel, color = CrimsonGlow)
        }
    }
}
