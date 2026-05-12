package com.nazrul.nextrack.features.work

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.Calendar

// Category colors and data
val categoryColors = mapOf(
    "Event" to Color(0xFFFF6B6B),
    "CCTV" to Color(0xFF4ECDC4),
    "Repair" to Color(0xFFFFA500),
    "Lighting" to Color(0xFFFFD700),
    "Installation" to Color(0xFF6C5CE7),
    "Other" to Color(0xFF95A5A6)
)

val workCategories = listOf("Event", "CCTV", "Repair", "Lighting", "Installation", "Other")
val workPriorities = listOf("Low", "Medium", "High", "Emergency")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkScreen(
    date: Long = System.currentTimeMillis(),
    onBack: () -> Unit,
    viewModel: AddWorkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    LaunchedEffect(date) {
        viewModel.setDate(date)
    }

    LaunchedEffect(uiState.savedSuccessfully) {
        if (uiState.savedSuccessfully) {
            onBack()
        }
    }
    
    var title by remember { mutableStateOf("") }
    var clientSearch by remember { mutableStateOf("") }
    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var categorySearch by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Installation") }
    var priority by remember { mutableStateOf("Medium") }
    var location by remember { mutableStateOf("") }

    // Financials
    var budget by remember { mutableStateOf("") }
    var advance by remember { mutableStateOf("") }

    // Date/Time Picker State
    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val dateFormat = remember { SimpleDateFormat("EEE, MMM dd", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val filteredClients = remember(clientSearch) {
        if (clientSearch.isBlank()) {
            uiState.networkEntities.take(5)
        } else {
            uiState.networkEntities.filter {
                it.name.contains(clientSearch, ignoreCase = true)
            }.take(6)
        }
    }

    val filteredCategories = remember(categorySearch) {
        if (categorySearch.isBlank()) {
            workCategories.take(5)
        } else {
            workCategories.filter {
                it.contains(categorySearch, ignoreCase = true)
            }
        }
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = uiState.date)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { viewModel.setDate(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Start Time Picker Dialog
    if (showStartTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = if (uiState.startTime != null) {
                Calendar.getInstance().apply { timeInMillis = uiState.startTime!! }.get(Calendar.HOUR_OF_DAY)
            } else 9,
            initialMinute = if (uiState.startTime != null) {
                Calendar.getInstance().apply { timeInMillis = uiState.startTime!! }.get(Calendar.MINUTE)
            } else 0
        )
        TimePickerModal(
            onDismiss = { showStartTimePicker = false },
            onConfirm = {
                val cal = Calendar.getInstance().apply { timeInMillis = uiState.date }
                cal.set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                cal.set(Calendar.MINUTE, timePickerState.minute)
                viewModel.setStartTime(cal.timeInMillis)
                showStartTimePicker = false
            },
            timePickerState = timePickerState
        )
    }

    // End Time Picker Dialog
    if (showEndTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = if (uiState.endTime != null) {
                Calendar.getInstance().apply { timeInMillis = uiState.endTime!! }.get(Calendar.HOUR_OF_DAY)
            } else 17,
            initialMinute = if (uiState.endTime != null) {
                Calendar.getInstance().apply { timeInMillis = uiState.endTime!! }.get(Calendar.MINUTE)
            } else 0
        )
        TimePickerModal(
            onDismiss = { showEndTimePicker = false },
            onConfirm = {
                val cal = Calendar.getInstance().apply { timeInMillis = uiState.date }
                cal.set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                cal.set(Calendar.MINUTE, timePickerState.minute)
                viewModel.setEndTime(cal.timeInMillis)
                showEndTimePicker = false
            },
            timePickerState = timePickerState
        )
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            AppTopBar(
                title = "Create New Project",
                subtitle = "Fast and secure setup",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.background.copy(alpha = 0.95f),
                tonalElevation = 8.dp
            ) {
                Box(Modifier.padding(spacing.screenPadding).padding(bottom = spacing.md)) {
                    Button(
                        onClick = {
                            selectedEntity?.let {
                                viewModel.saveWork(
                                    networkEntityId = it.id,
                                    title = title,
                                    category = selectedCategory,
                                    description = "",
                                    status = "Scheduled",
                                    location = location,
                                    priority = priority,
                                    income = budget.toDoubleOrNull() ?: 0.0,
                                    advancePaid = advance.toDoubleOrNull() ?: 0.0,
                                    workerCost = 0.0,
                                    equipmentCost = 0.0,
                                    transportCost = 0.0,
                                    progress = 0,
                                    notes = ""
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                        enabled = title.isNotBlank() && selectedEntity != null && !uiState.isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexTheme.colors.primary,
                            contentColor = Color.White,
                            disabledContainerColor = NexTheme.colors.primary.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                        } else {
                            Text("Launch Project", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.screenPadding, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Project Title
            PremiumTextField(
                value = title,
                onValueChange = { title = it },
                label = "Project Title",
                placeholder = "e.g., Wedding Lighting Setup",
                modifier = Modifier.fillMaxWidth()
            )

            // Client Search with Suggestions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PremiumSearchInput(
                    value = clientSearch,
                    onValueChange = { clientSearch = it },
                    placeholder = "Search client...",
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(
                    visible = filteredClients.isNotEmpty() && clientSearch.isNotEmpty() || (clientSearch.isEmpty() && selectedEntity == null),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
                    ) {
                        Column {
                            filteredClients.forEach { client ->
                                SuggestionItem(
                                    suggestion = SuggestionItemData(
                                        id = client.id.toString(),
                                        title = client.name,
                                        subtitle = "Client",
                                        color = NexTheme.colors.primary
                                    ),
                                    onClick = {
                                        selectedEntity = client
                                        clientSearch = ""
                                    }
                                )
                            }
                        }
                    }
                }

                if (selectedEntity != null) {
                    Surface(
                        shape = RoundedCornerShape(NexTheme.radius.full),
                        color = NexTheme.colors.primary.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, NexTheme.colors.primary.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                selectedEntity!!.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = NexTheme.colors.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove",
                                modifier = Modifier.size(16.dp).clickable { selectedEntity = null },
                                tint = NexTheme.colors.primary
                            )
                        }
                    }
                }
            }

            // Category Search with Suggestions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PremiumSearchInput(
                    value = categorySearch,
                    onValueChange = { categorySearch = it },
                    placeholder = "Search category...",
                    brandColor = categoryColors[selectedCategory] ?: NexTheme.colors.primary,
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(
                    visible = filteredCategories.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
                    ) {
                        Column {
                            filteredCategories.forEach { cat ->
                                SuggestionItem(
                                    suggestion = SuggestionItemData(
                                        id = cat,
                                        title = cat,
                                        subtitle = "Category",
                                        color = categoryColors[cat] ?: NexTheme.colors.primary
                                    ),
                                    onClick = {
                                        selectedCategory = cat
                                        categorySearch = ""
                                    }
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(NexTheme.radius.full),
                    color = (categoryColors[selectedCategory] ?: NexTheme.colors.primary).copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, (categoryColors[selectedCategory] ?: NexTheme.colors.primary).copy(alpha = 0.2f))
                ) {
                    Text(
                        selectedCategory,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = categoryColors[selectedCategory] ?: NexTheme.colors.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Priority
            PremiumSearchInput(
                value = priority,
                onValueChange = { },
                placeholder = priority,
                modifier = Modifier.fillMaxWidth().clickable {
                    val options = workPriorities
                    priority = options[(options.indexOf(priority) + 1) % options.size]
                }
            )

            // Date and Time
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                shape = RoundedCornerShape(22.dp),
                color = colors.surface.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Event, null, tint = NexTheme.colors.primary, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scheduled Date", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Text(dateFormat.format(Date(uiState.date)), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Start and End Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TimePickerCard(
                    label = "Start Time",
                    time = if (uiState.startTime != null) timeFormat.format(Date(uiState.startTime!!)) else "09:00 AM",
                    onClick = { showStartTimePicker = true },
                    modifier = Modifier.weight(1f)
                )
                TimePickerCard(
                    label = "End Time",
                    time = if (uiState.endTime != null) timeFormat.format(Date(uiState.endTime!!)) else "05:00 PM",
                    onClick = { showEndTimePicker = true },
                    modifier = Modifier.weight(1f)
                )
            }

            // Location
            PremiumTextField(
                value = location,
                onValueChange = { location = it },
                label = "Location / Venue",
                placeholder = "Enter address or venue name",
                modifier = Modifier.fillMaxWidth()
            )

            // Budget and Advance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PremiumTextField(
                    value = budget,
                    onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) budget = it },
                    label = "Total Budget (৳)",
                    placeholder = "0.00",
                    modifier = Modifier.weight(1f)
                )
                PremiumTextField(
                    value = advance,
                    onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) advance = it },
                    label = "Advance Paid (৳)",
                    placeholder = "0.00",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(100.dp))
        }
    }
}

@Composable
fun TimePickerCard(
    label: String,
    time: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NexTheme.colors.surface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f)),
        modifier = modifier.clickable(onClick = onClick).height(58.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textSecondary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AccessTime, null, tint = NexTheme.colors.textMuted, modifier = Modifier.size(14.dp))
                Text(time, style = MaterialTheme.typography.bodyMedium, color = NexTheme.colors.textPrimary, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerModal(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    timePickerState: TimePickerState
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        title = {
            Text("Select Time", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            TimePicker(state = timePickerState)
        }
    )
}
