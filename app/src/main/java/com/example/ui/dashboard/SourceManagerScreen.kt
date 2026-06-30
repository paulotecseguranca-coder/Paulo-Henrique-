package com.example.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.CalendarSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceManagerScreen(
    viewModel: DashboardViewModel,
    onNavigateBack: () -> Unit
) {
    val sources by viewModel.sources.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    // Observe sync messages and show snackbars
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(syncMessage) {
        syncMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSyncMessage()
        }
    }

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text("Gerenciar Contas", fontWeight = FontWeight.Bold, color = Color(0xFF6750A4)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = Color(0xFF6750A4))
                    }
                },
                actions = {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color(0xFF6750A4),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                    } else {
                        IconButton(onClick = { viewModel.syncAll() }) {
                            Icon(Icons.Default.Sync, contentDescription = "Sincronizar Tudo", tint = Color(0xFF6750A4))
                        }
                    }
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Color(0xFF6750A4),
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("add_account_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Adicionar Conta")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFFFEF7FF)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "CONEXÕES E SINCRONIZAÇÃO",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (sources.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.CloudOff,
                            contentDescription = "Sem conexões",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Nenhuma plataforma conectada",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Toque no botão '+' para conectar uma conta",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(sources) { source ->
                        SourceItemRow(
                            source = source,
                            onToggleActive = { viewModel.toggleSourceActive(source) },
                            onSyncNow = { viewModel.syncSource(source.id) },
                            onDelete = { viewModel.deleteSource(source.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddSourceDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, type, info, color ->
                viewModel.addSource(name, type, info, color)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun SourceItemRow(
    source: CalendarSource,
    onToggleActive: () -> Unit,
    onSyncNow: () -> Unit,
    onDelete: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    val itemColor = Color(android.graphics.Color.parseColor(source.colorHex))

    val platformIcon = when (source.type) {
        "GOOGLE" -> Icons.Default.CloudSync
        "OUTLOOK" -> Icons.Default.Email
        "ICLOUD" -> Icons.Default.LaptopMac
        "ICAL_URL" -> Icons.Default.Link
        "LOCAL" -> Icons.Default.PhoneAndroid
        else -> Icons.Default.CalendarMonth
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(itemColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = platformIcon,
                            contentDescription = source.type,
                            tint = itemColor
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = source.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = source.urlOrAccount,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                Switch(
                    checked = source.isActive,
                    onCheckedChange = { onToggleActive() },
                    modifier = Modifier.testTag("source_switch_${source.id}")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Last Synced label
                val lastSyncedStr = if (source.lastSynced > 0L) {
                    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    "Sincronizado: ${sdf.format(Date(source.lastSynced))}"
                } else {
                    "Nunca sincronizado"
                }

                Text(
                    text = lastSyncedStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (source.type != "LOCAL" && source.type != "MANUAL") {
                        IconButton(
                            onClick = onSyncNow,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Sync,
                                contentDescription = "Sincronizar agora",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Remover conta",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSourceDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, info: String, color: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("ICAL_URL") }
    var info by remember { mutableStateOf("") }
    var selectedColorIdx by remember { mutableStateOf(0) }

    val platformTypes = listOf(
        Pair("ICAL_URL", "Feed iCal (URL)"),
        Pair("GOOGLE", "Google Calendar"),
        Pair("OUTLOOK", "Microsoft Outlook"),
        Pair("ICLOUD", "Apple iCloud"),
        Pair("LOCAL", "Calendário Android")
    )

    val colorPalette = listOf(
        "#4285F4", // Google Blue
        "#0078D4", // Outlook Blue
        "#E06666", // Apple Red
        "#4CAF50", // Material Green
        "#9C27B0", // Purple
        "#FF9800"  // Orange
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Conectar Nova Conta",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Label Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da Agenda") },
                    placeholder = { Text("Ex: Meu Trabalho, Minha Faculdade") },
                    modifier = Modifier.fillMaxWidth().testTag("account_name_field"),
                    singleLine = true
                )

                // Platform Type selection
                Text("Selecione a Plataforma:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    var expanded by remember { mutableStateOf(false) }
                    val currentLabel = platformTypes.find { it.first == selectedType }?.second ?: "Selecione"

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            onClick = { expanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(currentLabel, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }

                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            platformTypes.forEach { (type, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        selectedType = type
                                        expanded = false
                                        // Set default name and URL/info based on type
                                        if (name.isEmpty()) {
                                            name = when(type) {
                                                "GOOGLE" -> "Google Calendar"
                                                "OUTLOOK" -> "Outlook Work"
                                                "ICLOUD" -> "iCloud Família"
                                                "LOCAL" -> "Dispositivo Android"
                                                else -> ""
                                            }
                                        }
                                        if (type == "LOCAL") {
                                            info = "Sistema Android"
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Info input (URL or Account name)
                if (selectedType == "ICAL_URL") {
                    OutlinedTextField(
                        value = info,
                        onValueChange = { info = it },
                        label = { Text("URL do Feed iCal (.ics)") },
                        placeholder = { Text("https://exemplo.com/agenda.ics") },
                        modifier = Modifier.fillMaxWidth().testTag("account_info_field"),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) }
                    )
                } else if (selectedType != "LOCAL") {
                    OutlinedTextField(
                        value = info,
                        onValueChange = { info = it },
                        label = { Text("E-mail ou Conta") },
                        placeholder = { Text("usuario@email.com") },
                        modifier = Modifier.fillMaxWidth().testTag("account_info_field"),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) }
                    )
                }

                // Color Picker Presets
                Text("Cor dos Eventos:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    colorPalette.forEachIndexed { idx, colorHex ->
                        val parsedColor = Color(android.graphics.Color.parseColor(colorHex))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(parsedColor)
                                .clickable { selectedColorIdx = idx }
                                .border(
                                    width = if (selectedColorIdx == idx) 3.dp else 0.dp,
                                    color = if (selectedColorIdx == idx) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColorIdx == idx) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selecionado",
                                    tint = if (idx == 5) Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (name.isNotEmpty()) {
                                onConfirm(
                                    name,
                                    selectedType,
                                    if (selectedType == "LOCAL") "Android" else info,
                                    colorPalette[selectedColorIdx]
                                )
                            }
                        },
                        enabled = name.isNotEmpty() && (selectedType == "LOCAL" || info.isNotEmpty()),
                        modifier = Modifier.testTag("confirm_add_account_button")
                    ) {
                        Text("Salvar")
                    }
                }
            }
        }
    }
}
