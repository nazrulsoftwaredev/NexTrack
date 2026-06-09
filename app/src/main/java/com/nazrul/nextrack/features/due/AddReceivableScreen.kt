package com.nazrul.nextrack.features.due

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.SuggestionItem
import com.nazrul.nextrack.core.ui.components.SuggestionItemData
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.textField.SearchSuggestionTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReceivableScreen(
    onBack: () -> Unit,
    viewModel: DueViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val peopleList by viewModel.peopleList.collectAsStateWithLifecycle()
    val activeProjects by viewModel.activeProjects.collectAsStateWithLifecycle()

    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var clientQuery by rememberSaveable { mutableStateOf("") }
    var showClientSuggestions by remember { mutableStateOf(false) }

    var amount by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedProject by remember { mutableStateOf<WorkLog?>(null) }

    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    val filteredClients by remember(clientQuery, peopleList) {
        derivedStateOf {
            if (clientQuery.isBlank()) peopleList.take(6)
            else peopleList.filter { it.name.contains(clientQuery, true) }.take(8)
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate)
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = { datePickerState.selectedDateMillis?.let { dueDate = it }; showDatePicker = false }) { Text("Save") }
        }, dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }) {
            DatePicker(state = datePickerState)
        }
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Add Receivable",
                subtitle = "Track expected payments",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = colors.surface,
                tonalElevation = 10.dp,
                shadowElevation = 12.dp,
                modifier = Modifier.imePadding()
            ) {
                AppButton(
                    text = "Save Receivable",
                    enabled = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md)
                        .navigationBarsPadding()
                        .height(56.dp),
                    onClick = {
                        val entity = selectedEntity
                        val amt = amount.toDoubleOrNull() ?: 0.0

                        if (entity == null) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please select a person who owes you")
                        } else if (amount.isBlank() || amt <= 0.0) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Amount must be greater than zero")
                        } else {
                            viewModel.addDue(
                                person = entity,
                                amount = amt,
                                dueDate = dueDate,
                                type = DueType.Receivable,
                                notes = notes.trim(),
                                workLogId = selectedProject?.id
                            )
                            onBack()
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Spacer(Modifier.height(spacing.sm))

            /**
             * HERO CARD
             */
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPadding),
                shape = RoundedCornerShape(radius.xl),
                color = colors.success.copy(alpha = 0.08f)
            ) {
                Column(
                    modifier = Modifier.padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    Text(
                        text = "New Receivable",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.success
                    )
                    Text(
                        text = "Log payments people owe you for services or loans.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                }
            }

            /**
             * CONTACT
             */
            ModernSection(title = "WHO OWES YOU?") {
                SearchSuggestionTextField(
                    value = selectedEntity?.name ?: clientQuery,
                    onValueChange = {
                        clientQuery = it
                        selectedEntity = null
                        showClientSuggestions = true
                    },
                    label = "Person Name",
                    placeholder = "Search contact...",
                    showSuggestions = showClientSuggestions && selectedEntity == null,
                    onSuggestionsDismiss = { showClientSuggestions = false },
                    suggestions = {
                        filteredClients.forEach { entity ->
                            SuggestionItem(
                                suggestion = SuggestionItemData(
                                    id = entity.id.toString(),
                                    title = entity.name,
                                    subtitle = entity.relationshipType,
                                    color = colors.primary
                                ), onClick = {
                                    selectedEntity = entity
                                    clientQuery = entity.name
                                    showClientSuggestions = false
                                })
                        }
                    },
                    leadingIcon = Icons.Default.Person
                )
                AppTextField(
                    value = amount,
                    onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
                    label = "Amount (৳)",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    leadingIcon = { Icon(Icons.Default.Payments, null, tint = colors.success) },
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(radius.lg),
                    color = colors.surfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(spacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        Icon(Icons.Default.CalendarToday, null, tint = colors.primary)
                        Column {
                            Text("Due Date", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text(dateFormat.format(Date(dueDate)), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AppTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Description",
                    placeholder = "What is this for?",
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp)
                )
            }

            /**
             * LINK TO PROJECT
             */
            val clientProjects = remember(selectedEntity, activeProjects) {
                selectedEntity?.let { entity -> activeProjects.filter { it.networkEntityId == entity.id } } ?: emptyList()
            }
            if (clientProjects.isNotEmpty()) {
                ModernSection(title = "LINK TO PROJECT (OPTIONAL)") {
                    clientProjects.forEach { project ->
                        val isSelected = selectedProject?.id == project.id
                        Surface(
                            onClick = { selectedProject = if (isSelected) null else project },
                            shape = RoundedCornerShape(radius.lg),
                            color = if (isSelected) colors.primary.copy(alpha = 0.1f) else colors.surfaceVariant.copy(alpha = 0.3f),
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, colors.primary) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.md)
                            ) {
                                Icon(Icons.Default.Work, null, tint = if (isSelected) colors.primary else colors.textMuted)
                                Text(project.title, style = MaterialTheme.typography.bodyMedium, color = if (isSelected) colors.primary else colors.textPrimary)
                            }
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun ModernSection(
    title: String, content: @Composable ColumnScope.() -> Unit
) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    val radius = NexTheme.radius

    Column(
        modifier = Modifier.padding(horizontal = spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textMuted
        )
        Surface(
            shape = RoundedCornerShape(radius.xl),
            color = colors.surface,
        ) {
            Column(
                modifier = Modifier.padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                content = content
            )
        }
    }
}
