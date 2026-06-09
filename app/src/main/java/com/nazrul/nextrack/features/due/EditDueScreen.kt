package com.nazrul.nextrack.features.due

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDueScreen(
    onBack: () -> Unit,
    viewModel: DueDetailsViewModel = hiltViewModel()
) {
    val due by viewModel.due.collectAsStateWithLifecycle()
    val person by viewModel.person.collectAsStateWithLifecycle()

    due?.let { d ->
        EditDueContent(
            initialAmount = d.totalAmount.toString(),
            initialNotes = d.notes,
            initialDueDate = d.dueDate,
            personName = person?.name ?: "Unknown",
            dueTypeLabel = d.type.name,
            isSaving = false,
            isStoreDue = d.canHaveItems,
            onBack = onBack,
            onSave = { amount, notes, dueDate ->
                viewModel.updateDue(d.copy(totalAmount = amount, notes = notes, dueDate = dueDate))
                onBack()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditDueContent(
    initialAmount: String,
    initialNotes: String,
    initialDueDate: Long,
    personName: String,
    dueTypeLabel: String,
    isSaving: Boolean,
    isStoreDue: Boolean,
    onBack: () -> Unit,
    onSave: (amount: Double, notes: String, dueDate: Long) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var amount by rememberSaveable { mutableStateOf(initialAmount) }
    var notes by rememberSaveable { mutableStateOf(initialNotes) }
    var dueDate by rememberSaveable { mutableLongStateOf(initialDueDate) }
    var showDatePicker by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDate = it }
                    showDatePicker = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Edit Due",
                subtitle = personName,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        },
        bottomBar = {
            Surface(color = colors.surface, tonalElevation = 10.dp) {
                AppButton(
                    text = if (isSaving) "Saving..." else "Save Changes",
                    onClick = {
                        val parsed = amount.toDoubleOrNull() ?: return@AppButton
                        onSave(parsed, notes, dueDate)
                    },
                    enabled = amount.isNotBlank() && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md)
                        .navigationBarsPadding()
                        .height(56.dp)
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

            // Hero card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPadding),
                shape = RoundedCornerShape(radius.xl),
                color = colors.primary.copy(alpha = 0.08f)
            ) {
                Column(
                    modifier = Modifier.padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    Text(
                        text = "Edit Due",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (isStoreDue) "Update notes for this due." else "Update amount, due date, or notes for this due.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Surface(
                            shape = RoundedCornerShape(radius.md),
                            color = colors.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = dueTypeLabel,
                                modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                        }
                        if (!isStoreDue) {
                            Surface(
                                shape = RoundedCornerShape(radius.md),
                                color = colors.surfaceVariant,
                                onClick = { showDatePicker = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                                ) {
                                    Icon(Icons.Default.CalendarMonth, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = dateFormat.format(Date(dueDate)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Amount & Notes section
            EditDueSection(title = "DUE DETAILS") {
                AppTextField(
                    value = amount,
                    onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) amount = it },
                    label = "Amount",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    enabled = !isStoreDue,
                    leadingIcon = {
                        Icon(Icons.Default.Payments, null, tint = colors.success)
                    }
                )
            }

            EditDueSection(title = "NOTES") {
                AppTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes",
                    placeholder = "Add a note...",
                    singleLine = false,
                    modifier = Modifier.heightIn(min = 100.dp),
                    leadingIcon = {
                        Icon(Icons.Default.Description, null, tint = colors.primary)
                    }
                )
            }
        }
    }
}

@Composable
private fun EditDueSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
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
            color = colors.surface
        ) {
            Column(
                modifier = Modifier.padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                content = content
            )
        }
    }
}
