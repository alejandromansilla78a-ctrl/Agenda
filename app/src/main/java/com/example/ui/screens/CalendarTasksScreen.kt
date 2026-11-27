package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AgendaTask
import com.example.model.TaskCategory
import com.example.model.UiState
import com.example.ui.components.EmptyAgendaCard
import com.example.ui.components.TaskItemCard
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import java.util.Calendar

private enum class AgendaFilter(val labelEs: String) {
    PENDING("Pendientes"),
    ALL("Todas"),
    TASK("Tareas"),
    EXAM("Exámenes"),
    EVENT("Eventos")
}

@Composable
fun CalendarTasksScreen(
    selectedDateIso: String?,
    onSelectDateIso: (String?) -> Unit,
    tasksState: UiState<List<AgendaTask>>,
    onToggleTask: (AgendaTask) -> Unit,
    onEditTask: (AgendaTask) -> Unit,
    onDeleteTask: (AgendaTask) -> Unit,
    onAddTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var activeFilter by remember { mutableStateOf(AgendaFilter.PENDING) }

    val allTasks = (tasksState as? UiState.Success)?.data ?: emptyList()

    val tasksByDate = remember(allTasks) {
        allTasks.groupBy { it.dueDate }
    }

    val filteredTasks = remember(allTasks, selectedDateIso, activeFilter) {
        allTasks.filter { task ->
            val matchesDate = selectedDateIso == null || task.dueDate == selectedDateIso
            val matchesFilter = when (activeFilter) {
                AgendaFilter.PENDING -> !task.completed
                AgendaFilter.ALL -> true
                AgendaFilter.TASK -> task.category == TaskCategory.TASK.raw || task.category == TaskCategory.PROJECT.raw
                AgendaFilter.EXAM -> task.category == TaskCategory.EXAM.raw
                AgendaFilter.EVENT -> task.category == TaskCategory.EVENT.raw
            }
            matchesDate && matchesFilter
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("calendar_tasks_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MonthlyCalendarCard(
                year = displayYear,
                monthZeroBased = displayMonth,
                selectedDateIso = selectedDateIso,
                tasksByDate = tasksByDate,
                onPrevMonth = {
                    if (displayMonth == 0) {
                        displayMonth = 11
                        displayYear -= 1
                    } else {
                        displayMonth -= 1
                    }
                },
                onNextMonth = {
                    if (displayMonth == 11) {
                        displayMonth = 0
                        displayYear += 1
                    } else {
                        displayMonth += 1
                    }
                },
                onDayClick = { iso ->
                    onSelectDateIso(if (selectedDateIso == iso) null else iso)
                }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AgendaFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (selectedDateIso != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Día: ${DateUtils.formatFriendlyDateEs(selectedDateIso)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonGlow
                    )
                    TextButton(onClick = { onSelectDateIso(null) }) {
                        Text("Ver todos", color = TextSecondary)
                    }
                }
            }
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
                        icon = Icons.Rounded.EventNote,
                        title = "Error al cargar agenda",
                        subtitle = tasksState.message
                    )
                }
            }
            is UiState.Success -> {
                if (filteredTasks.isEmpty()) {
                    item {
                        EmptyAgendaCard(
                            icon = Icons.Rounded.EventNote,
                            title = "Sin tareas pendientes",
                            subtitle = if (selectedDateIso != null) {
                                "No hay elementos para este día. Agrega una tarea, examen o evento."
                            } else {
                                "No hay elementos en este filtro."
                            },
                            actionLabel = "Agregar pendiente",
                            onAction = onAddTaskClick
                        )
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskItemCard(
                            task = task,
                            onToggleComplete = { onToggleTask(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarCard(
    year: Int,
    monthZeroBased: Int,
    selectedDateIso: String?,
    tasksByDate: Map<String, List<AgendaTask>>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (String) -> Unit
) {
    val cells = remember(year, monthZeroBased) {
        DateUtils.buildMonthGrid(year, monthZeroBased)
    }
    val dayHeaders = listOf("dom", "lun", "mar", "mié", "jue", "vie", "sáb")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPrevMonth,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_prev_month),
                        tint = Color.White
                    )
                }
                Text(
                    text = DateUtils.formatMonthYearEs(year, monthZeroBased),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_next_month),
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    week.forEach { cell ->
                        val iso = cell.isoDate
                        val dayTasks = if (iso != null) tasksByDate[iso].orEmpty() else emptyList()
                        val hasPending = dayTasks.any { !it.completed }
                        val isSelected = iso != null && iso == selectedDateIso

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .then(
                                    if (iso != null) Modifier.clickable { onDayClick(iso) }
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cell.dayOfMonth != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    cell.isToday -> CrimsonPrimary
                                                    isSelected -> CrimsonSoft
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .then(
                                                if (isSelected && !cell.isToday) {
                                                    Modifier.border(1.dp, CrimsonGlow, CircleShape)
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = Color.White
                                        )
                                    }
                                    if (dayTasks.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (hasPending) CrimsonGlow else TextMuted)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
