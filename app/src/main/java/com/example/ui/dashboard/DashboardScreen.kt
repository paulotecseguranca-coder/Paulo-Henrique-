package com.example.ui.dashboard

import android.Manifest
import android.os.Build
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CalendarSource
import com.example.data.Event
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToSourceManager: () -> Unit,
    onNavigateToNewEvent: () -> Unit,
    onNavigateToEditEvent: (String) -> Unit
) {
    val context = LocalContext.current
    val sources by viewModel.sources.collectAsState()
    val events by viewModel.events.collectAsState()
    val filteredEvents by viewModel.filteredEvents.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedSourceFilters by viewModel.selectedSourceFilters.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()

    var showEventDetailsBottomSheet by remember { mutableStateOf<Event?>(null) }
    var showSearchRow by remember { mutableStateOf(false) }

    // Request permissions (Notifications & Calendar)
    val notificationsPermissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(permission = Manifest.permission.POST_NOTIFICATIONS)
    } else null

    val calendarPermissionState = rememberPermissionState(permission = Manifest.permission.READ_CALENDAR)

    // Trigger notification permission request once
    LaunchedEffect(Unit) {
        notificationsPermissionState?.let {
            if (!it.status.isGranted) {
                it.launchPermissionRequest()
            }
        }
    }

    // Trigger background synchronization on startup
    LaunchedEffect(sources) {
        if (sources.isNotEmpty()) {
            viewModel.syncAll()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(syncMessage) {
        syncMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSyncMessage()
        }
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text("MultiSync Calendar", fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = Color(0xFF6750A4))
                        Text(
                            "Painel Central Bento Sincronizado",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1D1B20).copy(alpha = 0.6f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSearchRow = !showSearchRow }) {
                        Icon(Icons.Default.Search, contentDescription = "Pesquisar")
                    }
                    IconButton(onClick = onNavigateToSourceManager, modifier = Modifier.testTag("accounts_top_button")) {
                        Icon(Icons.Default.CloudQueue, contentDescription = "Conectar Contas")
                    }
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp).padding(end = 8.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF6750A4)
                        )
                    } else {
                        IconButton(onClick = { viewModel.syncAll() }) {
                            Icon(Icons.Default.Sync, contentDescription = "Sincronizar Tudo")
                        }
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToNewEvent,
                containerColor = Color(0xFF6750A4),
                contentColor = Color.White,
                modifier = Modifier.testTag("add_event_fab"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Criar Compromisso")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFFFEF7FF)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFEF7FF)),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // 1. Bento Header custom presentation Row (Capitalized Day and Date)
            item {
                val dayOfWeekLabel = remember(selectedDate) {
                    val sdf = SimpleDateFormat("EEEE", Locale("pt", "BR"))
                    sdf.format(selectedDate.time).replaceFirstChar { it.uppercase() }
                }
                val dayAndMonthLabel = remember(selectedDate) {
                    val sdf = SimpleDateFormat("d 'de' MMMM", Locale("pt", "BR"))
                    sdf.format(selectedDate.time)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = dayOfWeekLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6750A4),
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = dayAndMonthLabel,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Light,
                            color = Color(0xFF1D1B20),
                            letterSpacing = (-0.5).sp
                        )
                    }

                    // Avatar badge
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFEADDFF))
                            .border(1.dp, Color(0xFFD0BCFF), RoundedCornerShape(16.dp))
                            .clickable { onNavigateToSourceManager() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "MS",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF21005D)
                        )
                    }
                }
            }

            // 2. Animated Search Row input
            item {
                AnimatedVisibility(
                    visible = showSearchRow,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Pesquisar nos compromissos...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .testTag("search_events_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpar")
                                }
                            }
                        }
                    )
                }
            }

            // 3. Bento Card 1: Large Bento Cell Highlight
            item {
                val featuredEvent = filteredEvents.firstOrNull()
                val hasFeatured = featuredEvent != null

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clickable {
                            if (hasFeatured) {
                                showEventDetailsBottomSheet = featuredEvent
                            } else {
                                onNavigateToNewEvent()
                            }
                        },
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFD0BCFF)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF21005D))
                                    )
                                    val sourceName = if (hasFeatured) {
                                        sources.find { it.id == featuredEvent?.calendarSourceId }?.name ?: "Agenda Local"
                                    } else {
                                        "MultiSync Calendar"
                                    }
                                    Text(
                                        text = sourceName.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = Color(0xFF21005D).copy(alpha = 0.7f)
                                    )
                                }

                                Text(
                                    text = featuredEvent?.title ?: "Tudo Sincronizado!",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 28.sp,
                                    color = Color(0xFF21005D),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.4f))
                                    .padding(8.dp)
                            ) {
                                Text(text = if (hasFeatured) "🗓️" else "✨", fontSize = 18.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val timeLabel = if (hasFeatured && featuredEvent != null) {
                                val timeSdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                                if (featuredEvent.allDay) "O dia todo" else "${timeSdf.format(Date(featuredEvent.startTime))} — ${timeSdf.format(Date(featuredEvent.endTime))}"
                            } else {
                                "Nenhum compromisso pendente"
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF21005D))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = timeLabel,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            // Overlapping source colors
                            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                sources.take(3).forEach { src ->
                                    val col = Color(android.graphics.Color.parseColor(src.colorHex))
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .border(2.dp, Color(0xFFD0BCFF), CircleShape)
                                            .clip(CircleShape)
                                            .background(col)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Bento Row of Two Medium Cells
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Block 2: Connected stats
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(145.dp)
                            .clickable { onNavigateToSourceManager() },
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8DEF8)),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "CONECTADOS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = Color(0xFF49454F)
                                )

                                // Render small round initials
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    if (sources.isEmpty()) {
                                        Text("Local", fontSize = 11.sp, color = Color(0xFF49454F).copy(alpha = 0.6f))
                                    } else {
                                        sources.take(4).forEach { src ->
                                            val c = Color(android.graphics.Color.parseColor(src.colorHex))
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(c),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = src.name.take(1).uppercase(),
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFF3EDF7))
                                    .border(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.5f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${sources.size} Contas",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF49454F)
                                )
                            }
                        }
                    }

                    // Block 3: Alerts stats
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(145.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFD8E4)),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF633B48)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🔔", fontSize = 16.sp)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Alertas Ativos",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF633B48)
                                )
                                val alertCount = events.count { it.reminderMinutes >= 0 }
                                Text(
                                    text = "$alertCount eventos",
                                    fontSize = 10.sp,
                                    color = Color(0xFF633B48).copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // 5. Calendar Block (Bento styled Card)
            item {
                Spacer(modifier = Modifier.height(6.dp))
                CalendarMonthView(
                    selectedDate = selectedDate,
                    events = events,
                    sources = sources,
                    onDateSelected = { viewModel.selectDate(it) }
                )
            }

            // 6. Sync platforms filter (Quick filter row)
            item {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedSourceFilters.isEmpty(),
                            onClick = { viewModel.clearFilters() },
                            label = { Text("Todas") },
                            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    items(sources) { source ->
                        val isSelected = selectedSourceFilters.contains(source.id)
                        val color = Color(android.graphics.Color.parseColor(source.colorHex))
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.toggleSourceFilter(source.id) },
                            label = { Text(source.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.25f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                selectedLeadingIconColor = color
                            ),
                            modifier = Modifier.testTag("source_filter_${source.id}")
                        )
                    }
                }
            }

            // 7. Events List Subtitle Label
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val formattedDateLabel = remember(selectedDate) {
                        val sdf = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR"))
                        sdf.format(selectedDate.time).replaceFirstChar { it.uppercase() }
                    }
                    Text(
                        text = formattedDateLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6750A4)
                    )
                    Text(
                        text = "${filteredEvents.size} compromissos",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF1D1B20).copy(alpha = 0.6f)
                    )
                }
            }

            // 8. Dynamic list of events or Bento Empty State
            if (filteredEvents.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(24.dp)),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_banner_1782860249846),
                                contentDescription = "Calendário unificado",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Icon(
                            Icons.Outlined.EventBusy,
                            contentDescription = "Sem eventos",
                            modifier = Modifier.size(40.dp),
                            tint = Color(0xFF6750A4).copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Nenhum compromisso hoje",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D1B20)
                        )
                        Text(
                            "Sua agenda está livre! Toque no '+' para adicionar ou mude o filtro.",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1D1B20).copy(alpha = 0.6f),
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp)
                        )
                    }
                }
            } else {
                items(filteredEvents) { event ->
                    val source = sources.find { it.id == event.calendarSourceId }
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        EventItemRow(
                            event = event,
                            source = source,
                            onClick = { showEventDetailsBottomSheet = event }
                        )
                    }
                }
            }
        }
    }

    // Detail Bottom Sheet modal
    if (showEventDetailsBottomSheet != null) {
        val detailEvent = showEventDetailsBottomSheet!!
        val source = sources.find { it.id == detailEvent.calendarSourceId }
        val sourceColor = source?.colorHex?.let { Color(android.graphics.Color.parseColor(it)) } ?: MaterialTheme.colorScheme.primary

        ModalBottomSheet(
            onDismissRequest = { showEventDetailsBottomSheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header colored accent
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(sourceColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            source?.name ?: "Agenda Local",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = sourceColor
                        )
                    }

                    if (detailEvent.isImportant) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFECE5)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFE65100), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Importante", color = Color(0xFFE65100), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                    }
                }

                // Event Title
                Text(
                    text = detailEvent.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                // Date/Time info
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        val startSdf = SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale.getDefault())
                        val endSdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                        val dateText = if (detailEvent.allDay) {
                            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            "${sdf.format(Date(detailEvent.startTime))} (Dia todo)"
                        } else {
                            "${startSdf.format(Date(detailEvent.startTime))} - ${endSdf.format(Date(detailEvent.endTime))}"
                        }
                        Text(dateText, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                // Location
                detailEvent.location?.let { loc ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(loc, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                // Customized Reminder info
                val reminderLabel = when (detailEvent.reminderMinutes) {
                    -1 -> "Nenhum lembrete definido"
                    0 -> "Lembrete definido para a hora do evento"
                    else -> "Lembrete ativo para $detailEvent.reminderMinutes minutos antes"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        if (detailEvent.reminderMinutes >= 0) "Alerta personalizado ativo: $detailEvent.reminderMinutes min antes" else "Lembrete desativado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (detailEvent.reminderMinutes >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Description Notes
                detailEvent.description?.let { desc ->
                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    Text("NOTAS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(desc, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Actions edit & delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.deleteEvent(detailEvent)
                            showEventDetailsBottomSheet = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Excluir")
                    }

                    Button(
                        onClick = {
                            showEventDetailsBottomSheet = null
                            onNavigateToEditEvent(detailEvent.id)
                        },
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Editar Detalhes")
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarMonthView(
    selectedDate: Calendar,
    events: List<Event>,
    sources: List<CalendarSource>,
    onDateSelected: (Calendar) -> Unit
) {
    var calendarInstance by remember(selectedDate) {
        mutableStateOf(selectedDate.clone() as Calendar)
    }

    val daysInMonth = calendarInstance.getActualMaximum(Calendar.DAY_OF_MONTH)
    val year = calendarInstance.get(Calendar.YEAR)
    val month = calendarInstance.get(Calendar.MONTH)

    // Calculate first day of week
    val firstDayOfWeekCalendar = (calendarInstance.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }
    // Calendar.SUNDAY = 1, we want 0-6 indexing where Sunday is 0 or Monday is 0. Let's use Sunday is 0
    val dayOffset = firstDayOfWeekCalendar.get(Calendar.DAY_OF_WEEK) - 1

    val monthName = remember(calendarInstance) {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale("pt", "BR"))
        sdf.format(calendarInstance.time).replaceFirstChar { it.uppercase() }
    }

    val daysOfWeek = listOf("D", "S", "T", "Q", "Q", "S", "S")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Month swiper header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    val newCal = (selectedDate.clone() as Calendar).apply {
                        add(Calendar.MONTH, -1)
                    }
                    onDateSelected(newCal)
                }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mês anterior")
                }

                Text(
                    text = monthName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                IconButton(onClick = {
                    val newCal = (selectedDate.clone() as Calendar).apply {
                        add(Calendar.MONTH, 1)
                    }
                    onDateSelected(newCal)
                }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Próximo mês")
                }
            }

            // Days of week header
            Row(modifier = Modifier.fillMaxWidth()) {
                daysOfWeek.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Days grid
            val totalCells = daysInMonth + dayOffset
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0..6) {
                            val cellIdx = row * 7 + col
                            val dayNumber = cellIdx - dayOffset + 1

                            if (dayNumber in 1..daysInMonth) {
                                val cellDate = (calendarInstance.clone() as Calendar).apply {
                                    set(Calendar.DAY_OF_MONTH, dayNumber)
                                }

                                val isSelected = selectedDate.get(Calendar.YEAR) == year &&
                                        selectedDate.get(Calendar.MONTH) == month &&
                                        selectedDate.get(Calendar.DAY_OF_MONTH) == dayNumber

                                val isToday = Calendar.getInstance().let {
                                    it.get(Calendar.YEAR) == year &&
                                            it.get(Calendar.MONTH) == month &&
                                            it.get(Calendar.DAY_OF_MONTH) == dayNumber
                                }

                                // Find day events for indicators dots
                                val dayEvents = events.filter { event ->
                                    val evCal = Calendar.getInstance().apply { timeInMillis = event.startTime }
                                    evCal.get(Calendar.YEAR) == year &&
                                            evCal.get(Calendar.MONTH) == month &&
                                            evCal.get(Calendar.DAY_OF_MONTH) == dayNumber
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) Color(0xFF6750A4)
                                            else if (isToday) Color(0xFFEADDFF)
                                            else Color.Transparent
                                        )
                                        .clickable { onDateSelected(cellDate) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = dayNumber.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color.White
                                            else if (isToday) Color(0xFF21005D)
                                            else Color(0xFF1D1B20)
                                        )

                                        // Event Indicator dots
                                        if (dayEvents.isNotEmpty()) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                dayEvents.take(3).forEach { ev ->
                                                    val src = sources.find { it.id == ev.calendarSourceId }
                                                    val dotColor = src?.colorHex?.let { Color(android.graphics.Color.parseColor(it)) } ?: MaterialTheme.colorScheme.primary
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSelected) Color.White else dotColor)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventItemRow(
    event: Event,
    source: CalendarSource?,
    onClick: () -> Unit
) {
    val sourceColor = source?.colorHex?.let { Color(android.graphics.Color.parseColor(it)) } ?: MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("event_item_${event.id}"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Visual vertical channel accent stripe
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(sourceColor)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val timeSdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                    val timeString = if (event.allDay) {
                        "O dia todo"
                    } else {
                        "${timeSdf.format(Date(event.startTime))} - ${timeSdf.format(Date(event.endTime))}"
                    }
                    Text(
                        text = timeString,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )

                    event.location?.let { loc ->
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Default.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = loc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Important badge
            if (event.isImportant) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = "Importante",
                    tint = Color(0xFFFFC107)
                )
            } else if (event.reminderMinutes >= 0) {
                Icon(
                    Icons.Default.NotificationsActive,
                    contentDescription = "Lembrete ativo",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
