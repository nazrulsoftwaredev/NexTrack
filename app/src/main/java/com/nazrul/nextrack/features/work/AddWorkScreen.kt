package com.nazrul.nextrack.features.work

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkScreen(
    date: Long = System.currentTimeMillis(),
    onBack: () -> Unit,
    viewModel: AddWorkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(date) {
        viewModel.setDate(date)
    }

    LaunchedEffect(uiState.savedSuccessfully) {
        if (uiState.savedSuccessfully) {
            onBack()
        }
    }
    
    var title by remember { mutableStateOf("") }
    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var category by remember { mutableStateOf("Installation") }
    var priority by remember { mutableStateOf("Medium") }
    var location by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Scheduled") }
    var description by remember { mutableStateOf("") }
    
    // Financials
    var budget by remember { mutableStateOf("") }
    var advance by remember { mutableStateOf("") }
    var workerCost by remember { mutableStateOf("") }
    var equipmentCost by remember { mutableStateOf("") }
    var transportCost by remember { mutableStateOf("") }
    
    // Progress
    var progress by remember { mutableFloatStateOf(0f) }

    // Date Picker State
    var showDatePicker by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val dateFormat = remember { SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault()) }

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

    Scaffold(
        containerColor = Neutral900,
        topBar = {
            AppTopBar(
                title = "Create New Project",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Neutral100)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(bottom = 40.dp)
        ) {
            // Section 1: Project Identity
            FormSection(title = "Project Identity", icon = Icons.Default.Info) {
                AppTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Project Title",
                    placeholder = "e.g., Basundhara Wedding Lighting",
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(Modifier.height(16.dp))
                
                AppDropdown(
                    label = "Client / Customer",
                    options = uiState.networkEntities,
                    selectedOption = selectedEntity,
                    onOptionSelected = { selectedEntity = it },
                    optionToString = { it.name },
                    placeholder = "Select client from network",
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(Modifier.height(16.dp))
                
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) {
                        AppDropdown(
                            label = "Category",
                            options = listOf("Event", "CCTV", "Repair", "Lighting", "Installation", "Other"),
                            selectedOption = category,
                            onOptionSelected = { category = it },
                            optionToString = { it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        AppDropdown(
                            label = "Priority",
                            options = listOf("Low", "Medium", "High", "Emergency"),
                            selectedOption = priority,
                            onOptionSelected = { priority = it },
                            optionToString = { it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Section 2: Schedule
            FormSection(title = "Schedule", icon = Icons.Default.CalendarToday) {
                Surface(
                    color = Neutral850,
                    shape = RoundedCornerShape(NexTheme.radius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    border = BorderStroke(1.dp, Neutral800)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, null, tint = Primary400, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Scheduled Date", style = MaterialTheme.typography.labelSmall, color = Neutral400)
                            Text(dateFormat.format(Date(uiState.date)), style = MaterialTheme.typography.bodyMedium, color = Neutral100, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                Spacer(Modifier.height(12.dp))
                
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeInputCard(label = "Start Time", time = "09:00 AM", modifier = Modifier.weight(1f))
                    TimeInputCard(label = "End Time", time = "05:00 PM", modifier = Modifier.weight(1f))
                }
            }

            // Section 3: Location
            FormSection(title = "Location Details", icon = Icons.Default.LocationOn) {
                AppTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Venue / Address",
                    placeholder = "Enter full address or venue name",
                    leadingIcon = { Icon(Icons.Default.Map, null, tint = Neutral500) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Section 4: Financial Overview
            FormSection(title = "Financial Overview", icon = Icons.Default.Payments) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppTextField(
                        value = budget,
                        onValueChange = { budget = it },
                        label = "Total Budget (৳)",
                        placeholder = "0.00",
                        modifier = Modifier.weight(1f)
                    )
                    AppTextField(
                        value = advance,
                        onValueChange = { advance = it },
                        label = "Advance Paid (৳)",
                        placeholder = "0.00",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppTextField(
                        value = workerCost,
                        onValueChange = { workerCost = it },
                        label = "Worker Cost (৳)",
                        placeholder = "0.00",
                        modifier = Modifier.weight(1f)
                    )
                    AppTextField(
                        value = equipmentCost,
                        onValueChange = { equipmentCost = it },
                        label = "Equipment (৳)",
                        placeholder = "0.00",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = transportCost,
                    onValueChange = { transportCost = it },
                    label = "Transport Cost (৳)",
                    placeholder = "0.00",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Section 5: Status & Progress
            FormSection(title = "Additional Details", icon = Icons.Default.Notes) {
                Text("Initial Progress (${progress.toInt()}%)", style = MaterialTheme.typography.labelSmall, color = Neutral400)
                Slider(
                    value = progress,
                    onValueChange = { progress = it },
                    valueRange = 0f..100f,
                    steps = 3,
                    colors = SliderDefaults.colors(
                        thumbColor = Primary500,
                        activeTrackColor = Primary500,
                        inactiveTrackColor = Neutral800
                    )
                )
                
                Spacer(Modifier.height(12.dp))
                
                AppTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Internal Notes",
                    placeholder = "Specific instructions, materials list, etc.",
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(32.dp))

            AppButton(
                onClick = {
                    selectedEntity?.let {
                        viewModel.saveWork(
                            networkEntityId = it.id,
                            title = title,
                            category = category,
                            description = description,
                            status = "Scheduled", // Default status
                            location = location,
                            priority = priority,
                            startTime = null,
                            endTime = null,
                            income = budget.toDoubleOrNull() ?: 0.0,
                            advancePaid = advance.toDoubleOrNull() ?: 0.0,
                            workerCost = workerCost.toDoubleOrNull() ?: 0.0,
                            equipmentCost = equipmentCost.toDoubleOrNull() ?: 0.0,
                            transportCost = transportCost.toDoubleOrNull() ?: 0.0,
                            progress = progress.toInt(),
                            notes = ""
                        )
                    }
                },
                enabled = title.isNotBlank() && selectedEntity != null && !uiState.isSaving,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black)
                } else {
                    Text("Launch Project", style = MaterialTheme.typography.labelLarge, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun FormSection(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Neutral500, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Neutral500, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
fun TimeInputCard(label: String, time: String, modifier: Modifier = Modifier) {
    Surface(
        color = Neutral850,
        shape = RoundedCornerShape(NexTheme.radius.md),
        modifier = modifier.clickable { },
        border = BorderStroke(1.dp, Neutral800)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccessTime, null, tint = Neutral300, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(time, style = MaterialTheme.typography.bodyMedium, color = Neutral100, fontWeight = FontWeight.Medium)
            }
        }
    }
}
