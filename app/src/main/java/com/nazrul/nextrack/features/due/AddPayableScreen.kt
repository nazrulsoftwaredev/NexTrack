package com.nazrul.nextrack.features.due

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.PayableSubType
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
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import androidx.compose.ui.tooling.preview.Preview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPayableScreen(
    onBack: () -> Unit,
    viewModel: DueViewModel = hiltViewModel()
) {
    val peopleList by viewModel.peopleList.collectAsStateWithLifecycle()

    AddPayableContent(
        peopleList = peopleList,
        onBack = onBack,
        onAddDue = { person, amount, dueDate, type, subType, notes ->
            viewModel.addDue(
                person = person,
                amount = amount,
                dueDate = dueDate,
                type = type,
                subType = subType,
                notes = notes
            )
            onBack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPayableContent(
    peopleList: List<NetworkEntity>,
    onBack: () -> Unit,
    onAddDue: (NetworkEntity, Double, Long, DueType, PayableSubType, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var subType by rememberSaveable { mutableStateOf(PayableSubType.Individual) }
    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var clientQuery by rememberSaveable { mutableStateOf("") }
    var showClientSuggestions by remember { mutableStateOf(false) }

    var amount by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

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
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = "Add Payable",
                subtitle = "Track bills and debts",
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
                    text = if (subType == PayableSubType.Store) "Create Store Due" else "Save Payable",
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
                            val msg = if (subType == PayableSubType.Store) "Please select a store" else "Please select a person"
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error(msg)
                        } else if (subType == PayableSubType.Individual && (amount.isBlank() || amt <= 0.0)) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Amount must be greater than zero")
                        } else {
                            val finalAmount = amt
                            val finalDate = if (subType == PayableSubType.Store) System.currentTimeMillis() else dueDate
                            
                            onAddDue(entity, finalAmount, finalDate, DueType.Payable, subType, notes.trim())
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
                color = colors.error.copy(alpha = 0.08f)
            ) {
                Column(
                    modifier = Modifier.padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    Text(
                        text = "New Payable",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.error
                    )
                    Text(
                        text = "Track money you owe to individuals or credit purchases from stores.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                }
            }

            /**
             * PAYABLE TYPE
             */
            ModernSection(title = "WHAT TYPE OF PAYABLE?") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    TypeCard(
                        label = "Individual",
                        icon = Icons.Default.Person,
                        description = "Loan from person",
                        isSelected = subType == PayableSubType.Individual,
                        modifier = Modifier.weight(1f),
                        onClick = { subType = PayableSubType.Individual }
                    )
                    TypeCard(
                        label = "Store",
                        icon = Icons.Default.Store,
                        description = "Credit purchase",
                        isSelected = subType == PayableSubType.Store,
                        modifier = Modifier.weight(1f),
                        onClick = { subType = PayableSubType.Store }
                    )
                }
            }

            /**
             * CONTACT
             */
            ModernSection(title = if (subType == PayableSubType.Store) "WHICH STORE/COMPANY?" else "WHO DO YOU OWE?") {
                SearchSuggestionTextField(
                    value = selectedEntity?.name ?: clientQuery,
                    onValueChange = {
                        clientQuery = it
                        selectedEntity = null
                        showClientSuggestions = true
                    },
                    label = if (subType == PayableSubType.Store) "Store Name" else "Person Name",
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
                    }
                )
                AppTextField(
                    value = amount,
                    onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) amount = it },
                    label = "Amount (৳)",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                if (subType != PayableSubType.Store) {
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
        }
    }
}

@Composable
private fun TypeCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val radius = NexTheme.radius

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(radius.lg),
        color = if (isSelected) colors.primary.copy(alpha = 0.1f) else colors.surfaceVariant.copy(alpha = 0.2f),
        border = if (isSelected) BorderStroke(1.5.dp, colors.primary) else BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) colors.primary else colors.textMuted,
                modifier = Modifier.size(28.dp)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) colors.primary else colors.textPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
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

@Preview(showBackground = true)
@Composable
private fun AddPayableScreenPreview() {
    val samplePeople = listOf(
        NetworkEntity(id = 1L, name = "John Doe", phone = "1234567890", relationshipType = "Individual"),
        NetworkEntity(id = 2L, name = "Tech Store", phone = "0987654321", relationshipType = "Store")
    )
    com.nazrul.nextrack.core.ui.theme.NexTrackTheme {
        AddPayableContent(
            peopleList = samplePeople,
            onBack = {},
            onAddDue = { _, _, _, _, _, _ -> }
        )
    }
}

