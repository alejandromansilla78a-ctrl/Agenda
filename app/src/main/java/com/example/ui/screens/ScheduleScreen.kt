package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ScheduleBlock
import com.example.model.UiState
import com.example.ui.components.EmptyAgendaCard
import com.example.ui.components.ScheduleBlockCard
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils

@Composable
fun ScheduleScreen(
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    schedulesState: UiState<List<ScheduleBlock>>,
    onEditBlock: (ScheduleBlock) -> Unit,
    onDeleteBlock: (ScheduleBlock) -> Unit,
    onAddClassClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayDay = DateUtils.todayIsoDayOfWeek()
    val nowMinutes = DateUtils.currentMinutesOfDay()

    val allBlocks = (schedulesState as? UiState.Success)?.data ?: emptyList()
    val dayBlocks = allBlocks
        .filter { it.dayOfWeek.toInt() == selectedDay }
        .sortedBy { it.startMinutes }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("schedule_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (1..7).forEach { day ->
                val isSelected = selectedDay == day
                val isToday = todayDay == day
                val countForDay = allBlocks.count { it.dayOfWeek.toInt() == day }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectDay(day) }
                        .testTag("day_pill_$day"),
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isSelected -> CrimsonPrimary
                        isToday -> CrimsonSoft
                        else -> ObsidianSurface
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected || isToday) CrimsonPrimary else SubtleBorder
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = DateUtils.dayOfWeekShortEs(day),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) Color.White else TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = countForDay.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else CrimsonGlow
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = DateUtils.dayOfWeekFullEs(selectedDay),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${dayBlocks.size} ${if (dayBlocks.size == 1) "clase" else "clases"}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        when (schedulesState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CrimsonPrimary)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyAgendaCard(
                        icon = Icons.Rounded.CalendarViewWeek,
                        title = "Error al cargar horario",
                        subtitle = schedulesState.message
                    )
                }
            }
            is UiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (dayBlocks.isEmpty()) {
                        item {
                            EmptyAgendaCard(
                                icon = Icons.Rounded.CalendarViewWeek,
                                title = "Sin clases el ${DateUtils.dayOfWeekFullEs(selectedDay).lowercase()}",
                                subtitle = "Toca el botón + para registrar tus bloques horarios de este día.",
                                actionLabel = "Agregar clase",
                                onAction = onAddClassClick
                            )
                        }
                    } else {
                        items(dayBlocks, key = { it.id }) { block ->
                            val isCurrent = selectedDay == todayDay &&
                                nowMinutes in block.startMinutes.toInt() until block.endMinutes.toInt()
                            ScheduleBlockCard(
                                block = block,
                                isCurrentClass = isCurrent,
                                onEdit = { onEditBlock(block) },
                                onDelete = { onDeleteBlock(block) }
                            )
                        }
                    }
                }
            }
        }
    }
}
