package com.example.ui.dashboard

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CalendarSource
import com.example.data.Event
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventFormScreen(
    viewModel: DashboardViewModel,
    eventIdToEdit: String?,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val sources by viewModel.sources.collectAsState()
    val events by viewModel.events.collectAsState()

    val editingEvent = remember(eventIdToEdit, events) {
        events.find { it.id == eventIdToEdit }
    }

    var title by remember { mutableStateOf(editingEvent?.title ?: "") }
    var description by remember { mutableStateOf(editingEvent?.description ?: "") }
    var location by remember { mutableStateOf(editingEvent?.location ?: "") }
    var allDay by remember { mutableStateOf(editingEvent?.allDay ?: false) }
    var isImportant by remember { mutableStateOf(editingEvent?.isImportant ?: false) }

    // Start / End Calendars
    val startCalendar = remember {
        Calendar.getInstance().apply {
            editingEvent?.let { timeInMillis = it.startTime }
        }
    }
    val endCalendar = remember {
        Calendar.getInstance().apply {
            editingEvent?.let { timeInMillis = it.endTime } ?: add(Calendar.HOUR_OF_DAY, 1)
        }
    }

    // Refresh states when calendar changes
    var startDateText by remember { mutableStateOf("") }
    var startTimeText by remember { mutableStateOf("") }
    var endDateText by remember { mutableStateOf("") }
    var endTimeText by remember { mutableStateOf("") }

    val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun updateDateTimeStrings() {
        startDateText = dateFormatter.format(startCalendar.time)
        startTimeText = timeFormatter.format(startCalendar.time)
        endDateText = dateFormatter.format(endCalendar.time)
        endTimeText = timeFormatter.format(endCalendar.time)
    }

    LaunchedEffect(editingEvent) {
        updateDateTimeStrings()
    }

    // Selected account / source ID
    var selectedSourceId by remember {
        mutableStateOf(editingEvent?.calendarSourceId ?: -1)
    }

    // Reminder in minutes
    var selectedReminderMinutes by remember {
        mutableStateOf(editingEvent?.reminderMinutes ?: 15)
    }

    val reminderOptions = listOf(
        Pair(-1, "Nenhum"),
        Pair(0, "Na hora do evento"),
        Pair(5, "5 minutos antes"),
        Pair(15, "15 minutos antes"),
        Pair(30, "30 minutos antes"),
        Pair(60, "1 hora antes"),
        Pair(1440, "1 dia antes")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (editingEvent != null) "Editar Compromisso" else "Novo Compromisso",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6750A4)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = Color(0xFF6750A4))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        },
        containerColor = Color(0xFFFEF7FF)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título do Compromisso") },
                placeholder = { Text("Ex: Reunião de Alinhamento") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input"),
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            // Account/Calendar selector
            Text(
                "Agenda de Destino",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            var accountExpanded by remember { mutableStateOf(false) }
            val currentSelectedSource = sources.find { it.id == selectedSourceId }
            val selectedSourceName = currentSelectedSource?.name ?: "Agenda Local (Offline)"
            val selectedSourceColor = currentSelectedSource?.colorHex?.let { Color(android.graphics.Color.parseColor(it)) } ?: MaterialTheme.colorScheme.primary

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedCard(
                    onClick = { accountExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(selectedSourceColor)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(selectedSourceName, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }

                DropdownMenu(
                    expanded = accountExpanded,
                    onDismissRequest = { accountExpanded = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Option 1: Manual/Local offline calendar
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Agenda Local (Offline)")
                            }
                        },
                        onClick = {
                            selectedSourceId = -1
                            accountExpanded = false
                        }
                    )
                    // Other synced calendars
                    sources.forEach { source ->
                        val color = Color(android.graphics.Color.parseColor(source.colorHex))
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(source.name)
                                }
                            },
                            onClick = {
                                selectedSourceId = source.id
                                accountExpanded = false
                            }
                        )
                    }
                }
            }

            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            // Timings (Start and End)
            Text(
                "Data & Horário",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // All Day switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("O dia todo", style = MaterialTheme.typography.bodyLarge)
                }
                Switch(checked = allDay, onCheckedChange = { allDay = it })
            }

            // Start date/time selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Start Date Picker
                OutlinedCard(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                startCalendar.set(Calendar.YEAR, y)
                                startCalendar.set(Calendar.MONTH, m)
                                startCalendar.set(Calendar.DAY_OF_MONTH, d)
                                // If end time is before start time, advance it
                                if (endCalendar.before(startCalendar)) {
                                    endCalendar.timeInMillis = startCalendar.timeInMillis + 3600000
                                }
                                updateDateTimeStrings()
                            },
                            startCalendar.get(Calendar.YEAR),
                            startCalendar.get(Calendar.MONTH),
                            startCalendar.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Início", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Today, contentDescription = null, size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(startDateText, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Start Time Picker (only if not allDay)
                if (!allDay) {
                    OutlinedCard(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    startCalendar.set(Calendar.HOUR_OF_DAY, h)
                                    startCalendar.set(Calendar.MINUTE, m)
                                    if (endCalendar.before(startCalendar)) {
                                        endCalendar.timeInMillis = startCalendar.timeInMillis + 3600000
                                    }
                                    updateDateTimeStrings()
                                },
                                startCalendar.get(Calendar.HOUR_OF_DAY),
                                startCalendar.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Hora de Início", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(startTimeText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // End date/time selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // End Date Picker
                OutlinedCard(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                endCalendar.set(Calendar.YEAR, y)
                                endCalendar.set(Calendar.MONTH, m)
                                endCalendar.set(Calendar.DAY_OF_MONTH, d)
                                updateDateTimeStrings()
                            },
                            endCalendar.get(Calendar.YEAR),
                            endCalendar.get(Calendar.MONTH),
                            endCalendar.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Término", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Today, contentDescription = null, size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(endDateText, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // End Time Picker
                if (!allDay) {
                    OutlinedCard(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    endCalendar.set(Calendar.HOUR_OF_DAY, h)
                                    endCalendar.set(Calendar.MINUTE, m)
                                    updateDateTimeStrings()
                                },
                                endCalendar.get(Calendar.HOUR_OF_DAY),
                                endCalendar.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Hora de Término", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(endTimeText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            // Notifications/Reminders
            Text(
                "Lembretes & Alertas Personalizados",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Reminder minutes selector
            var reminderExpanded by remember { mutableStateOf(false) }
            val currentReminderLabel = reminderOptions.find { it.first == selectedReminderMinutes }?.second ?: "Selecione"

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedCard(
                    onClick = { reminderExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(currentReminderLabel, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }

                DropdownMenu(
                    expanded = reminderExpanded,
                    onDismissRequest = { reminderExpanded = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    reminderOptions.forEach { (minutes, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                selectedReminderMinutes = minutes
                                reminderExpanded = false
                            }
                        )
                    }
                }
            }

            // Flag as Important switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = if (isImportant) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Marcar como Importante (Prioridade Máxima)", style = MaterialTheme.typography.bodyLarge)
                }
                Switch(checked = isImportant, onCheckedChange = { isImportant = it })
            }

            Divider(color = Color(0xFFCAC4D0).copy(alpha = 0.5f))

            // Location Input
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Localização ou Link da Reunião") },
                placeholder = { Text("Ex: Google Meet, Zoom, Sala 4B") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) }
            )

            // Description Input
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notas ou Descrição") },
                placeholder = { Text("Adicione detalhes importantes sobre este compromisso...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Submit Button
            Button(
                onClick = {
                    if (title.isNotEmpty()) {
                        viewModel.saveEvent(
                            id = editingEvent?.id,
                            title = title,
                            description = description.ifEmpty { null },
                            location = location.ifEmpty { null },
                            startTime = startCalendar.timeInMillis,
                            endTime = endCalendar.timeInMillis,
                            allDay = allDay,
                            reminderMinutes = selectedReminderMinutes,
                            calendarSourceId = selectedSourceId,
                            isImportant = isImportant
                        )
                        onNavigateBack()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_event_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White),
                enabled = title.isNotEmpty()
            ) {
                Text(
                    if (editingEvent != null) "Atualizar Compromisso" else "Criar Compromisso",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Float helper function extension
@Composable
private fun Icon(imageVector: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String?, size: androidx.compose.ui.unit.Dp, tint: Color) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(size)
    )
}
