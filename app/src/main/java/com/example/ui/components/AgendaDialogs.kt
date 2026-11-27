package com.example.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AgendaTask
import com.example.model.ScheduleBlock
import com.example.model.Subject
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SubjectColorHexes
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.widgets.EventsWidget
import com.example.widgets.ScheduleWidget
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun SubjectEditorDialog(
    initial: Subject?,
    onDismiss: () -> Unit,
    onSave: (Subject) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var professor by remember { mutableStateOf(initial?.professor ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var credits by remember { mutableLongStateOf(initial?.credits ?: 4L) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: SubjectColorHexes.first()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = if (initial == null) "Nueva materia" else "Editar materia",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(60)
                        validationError = null
                    },
                    label = { Text("Nombre de la materia *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.take(20) },
                        label = { Text("Clave / Código") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it.take(40) },
                        label = { Text("Aula") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = professor,
                    onValueChange = { professor = it.take(60) },
                    label = { Text("Profesor / Docente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Créditos", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (credits > 0) credits-- },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Reducir créditos")
                        }
                        Text(
                            text = credits.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { if (credits < 30) credits++ },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Aumentar créditos")
                        }
                    }
                }
                Text("Color identificador", style = MaterialTheme.typography.titleSmall)
                ColorSwatchRow(selectedHex = colorHex, onSelect = { colorHex = it })
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = CrimsonGlow,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "Ingresa el nombre de la materia"
                    } else {
                        onSave(
                            (initial ?: Subject()).copy(
                                name = trimmed,
                                code = code.trim(),
                                professor = professor.trim(),
                                room = room.trim(),
                                credits = credits,
                                colorHex = colorHex
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.testTag("save_subject_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditorDialog(
    initial: ScheduleBlock?,
    defaultDayOfWeek: Int,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (ScheduleBlock) -> Unit
) {
    var selectedSubjectId by remember { mutableStateOf(initial?.subjectId ?: "") }
    var subjectName by remember { mutableStateOf(initial?.subjectName ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var dayOfWeek by remember { mutableIntStateOf(initial?.dayOfWeek?.toInt() ?: defaultDayOfWeek) }
    var startMinutes by remember { mutableIntStateOf(initial?.startMinutes?.toInt() ?: 480) }
    var endMinutes by remember { mutableIntStateOf(initial?.endMinutes?.toInt() ?: 570) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: SubjectColorHexes.first()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = if (initial == null) "Nueva clase en horario" else "Editar clase",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (subjects.isNotEmpty()) {
                    Text("Materia rápida", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjects.forEach { subject ->
                            val selected = selectedSubjectId == subject.id ||
                                (selectedSubjectId.isBlank() && subjectName.equals(subject.name, ignoreCase = true))
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedSubjectId = subject.id
                                    subjectName = subject.name
                                    if (room.isBlank() && subject.room.isNotBlank()) {
                                        room = subject.room
                                    }
                                    colorHex = subject.colorHex
                                    validationError = null
                                },
                                label = { Text(subject.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonSoft,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = subjectName,
                    onValueChange = {
                        subjectName = it.take(80)
                        validationError = null
                    },
                    label = { Text("Nombre de la clase *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("schedule_subject_input")
                )

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it.take(40) },
                    label = { Text("Aula / Laboratorio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Día de la semana", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..7).forEach { day ->
                        FilterChip(
                            selected = dayOfWeek == day,
                            onClick = { dayOfWeek = day },
                            label = { Text(DateUtils.dayOfWeekShortEs(day)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                TimeStepperRow(
                    label = "Inicio",
                    minutes = startMinutes,
                    onMinutesChange = { next ->
                        startMinutes = next.coerceIn(0, 1410)
                        if (endMinutes <= startMinutes) {
                            endMinutes = (startMinutes + 60).coerceAtMost(1440)
                        }
                        validationError = null
                    }
                )

                TimeStepperRow(
                    label = "Fin",
                    minutes = endMinutes,
                    onMinutesChange = { next ->
                        endMinutes = next.coerceIn(15, 1440)
                        validationError = null
                    }
                )

                Text("Color", style = MaterialTheme.typography.titleSmall)
                ColorSwatchRow(selectedHex = colorHex, onSelect = { colorHex = it })

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = CrimsonGlow,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = subjectName.trim()
                    when {
                        trimmed.isEmpty() -> validationError = "Ingresa el nombre de la clase"
                        endMinutes <= startMinutes -> validationError = "La hora de fin debe ser mayor que la de inicio"
                        else -> onSave(
                            (initial ?: ScheduleBlock()).copy(
                                subjectId = selectedSubjectId,
                                subjectName = trimmed,
                                room = room.trim(),
                                dayOfWeek = dayOfWeek.toLong(),
                                startMinutes = startMinutes.toLong(),
                                endMinutes = endMinutes.toLong(),
                                colorHex = colorHex
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.testTag("save_schedule_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
private fun TimeStepperRow(
    label: String,
    minutes: Int,
    onMinutesChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onMinutesChange(minutes - 15) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Restar 15 minutos")
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Text(
                    text = DateUtils.formatMinutes(minutes),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            IconButton(
                onClick = { onMinutesChange(minutes + 15) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Sumar 15 minutos")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    initial: AgendaTask?,
    defaultDueDate: String,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (AgendaTask) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var subjectName by remember { mutableStateOf(initial?.subjectName ?: "") }
    var category by remember { mutableStateOf(TaskCategory.fromRaw(initial?.category ?: "TASK")) }
    var priority by remember { mutableStateOf(TaskPriority.fromRaw(initial?.priority ?: "MEDIUM")) }
    var dueDate by remember { mutableStateOf(initial?.dueDate?.ifBlank { defaultDueDate } ?: defaultDueDate) }
    var hasTime by remember { mutableStateOf(initial?.dueTime?.isNotBlank() == true) }
    var timeMinutes by remember {
        val parsed = initial?.dueTime?.split(":")?.let { parts ->
            if (parts.size == 2) (parts[0].toIntOrNull() ?: 9) * 60 + (parts[1].toIntOrNull() ?: 0)
            else 540
        } ?: 540
        mutableIntStateOf(parsed)
    }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: SubjectColorHexes.first()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val initialMillis = remember(dueDate) {
            val cal = DateUtils.parseIsoDate(dueDate) ?: Calendar.getInstance()
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            utc.clear()
            utc.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
            utc.timeInMillis
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                            utc.timeInMillis = millis
                            dueDate = String.format(
                                Locale.US,
                                "%04d-%02d-%02d",
                                utc.get(Calendar.YEAR),
                                utc.get(Calendar.MONTH) + 1,
                                utc.get(Calendar.DAY_OF_MONTH)
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Elegir", color = CrimsonGlow)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = if (initial == null) "Nuevo pendiente" else "Editar pendiente",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(120)
                        validationError = null
                    },
                    label = { Text("Título *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                Text("Tipo", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelEs) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Text("Prioridad", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { prio ->
                        FilterChip(
                            selected = priority == prio,
                            onClick = { priority = prio },
                            label = { Text(prio.labelEs) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonSoft,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                if (subjects.isNotEmpty()) {
                    Text("Materia (opcional)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjects.forEach { subject ->
                            FilterChip(
                                selected = subjectName.equals(subject.name, ignoreCase = true),
                                onClick = {
                                    if (subjectName.equals(subject.name, ignoreCase = true)) {
                                        subjectName = ""
                                    } else {
                                        subjectName = subject.name
                                        colorHex = subject.colorHex
                                    }
                                },
                                label = { Text(subject.name) }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fecha: ${DateUtils.formatFriendlyDateEs(dueDate)} ($dueDate)")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Incluir hora límite", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = hasTime, onCheckedChange = { hasTime = it })
                }

                if (hasTime) {
                    TimeStepperRow(
                        label = "Hora",
                        minutes = timeMinutes,
                        onMinutesChange = { timeMinutes = it.coerceIn(0, 1425) }
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Notas / detalles") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Color", style = MaterialTheme.typography.titleSmall)
                ColorSwatchRow(selectedHex = colorHex, onSelect = { colorHex = it })

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = CrimsonGlow,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "Ingresa un título para el pendiente"
                    } else {
                        onSave(
                            (initial ?: AgendaTask()).copy(
                                title = trimmed,
                                description = description.trim(),
                                subjectName = subjectName.trim(),
                                category = category.raw,
                                priority = priority.raw,
                                dueDate = dueDate,
                                dueTime = if (hasTime) DateUtils.formatMinutes(timeMinutes) else "",
                                colorHex = colorHex
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
fun AccountWidgetsDialog(
    displayName: String?,
    email: String?,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current

    fun pinWidget(cls: Class<*>, label: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(ComponentName(context, cls), null, null)
                return
            }
        }
        Toast.makeText(
            context,
            "Mantén pulsada tu pantalla de inicio → Widgets → Agenda Plus ($label).",
            Toast.LENGTH_LONG
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text("Perfil y Widgets", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = displayName?.takeIf { it.isNotBlank() } ?: "Estudiante",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (!email.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                HorizontalDivider(color = SubtleBorder)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = CrimsonGlow)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Widgets de pantalla de inicio", style = MaterialTheme.typography.titleSmall)
                }

                Text(
                    text = "Añade tus widgets rojo y negro directamente al escritorio de Android:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { pinWidget(ScheduleWidget::class.java, "Horarios de hoy") }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CrimsonSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = CrimsonGlow)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Horarios de hoy", style = MaterialTheme.typography.titleSmall)
                            Text("Tus clases de hoy en tiempo real", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { pinWidget(EventsWidget::class.java, "Calendario") }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CrimsonSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = CrimsonGlow)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Calendario", style = MaterialTheme.typography.titleSmall)
                            Text("Semana actual y tareas pendientes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_sign_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = TextSecondary)
            }
        }
    )
}
