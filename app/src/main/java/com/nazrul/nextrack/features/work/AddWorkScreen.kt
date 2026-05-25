package com.nazrul.nextrack.features.work

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.textField.InputSearchTextField
import androidx.compose.ui.tooling.preview.Preview
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import com.nazrul.nextrack.ui.shell.AppShellState
import java.text.SimpleDateFormat
import java.util.*

private val WORK_CATEGORIES = listOf(
    "Event", "CCTV", "Repair", "Lighting", "Installation", "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkScreen(
    date: Long = System.currentTimeMillis(),
    onBack: () -> Unit,
    viewModel: AddWorkViewModel,
    shellState: AppShellState? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)

    LaunchedEffect(uiState.savedSuccessfully) {
        if (uiState.savedSuccessfully) currentOnBack()
    }

    AddWorkScreenContent(
        date = date,
        uiState = uiState,
        onBack = onBack,
        onSetDate = viewModel::setDate,
        onSaveWork = viewModel::saveWork,
        shellState = shellState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWorkScreenContent(
    date: Long = System.currentTimeMillis(),
    uiState: AddWorkUiState,
    onBack: () -> Unit,
    onSetDate: (Long) -> Unit,
    onSaveWork: (
        networkEntityId: Long,
        title: String,
        category: String,
        description: String,
        status: String,
        location: String,
        priority: String,
        income: Double,
        advancePaid: Double,
        workerCost: Double,
        equipmentCost: Double,
        transportCost: Double,
        progress: Int,
        notes: String
    ) -> Unit,
    shellState: AppShellState? = null
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val currentOnBack by rememberUpdatedState(onBack)

    // ───────────────── FORM STATE ─────────────────
    var title by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }

    var selectedClient by remember { mutableStateOf<NetworkEntity?>(null) }
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var categoryQuery by rememberSaveable { mutableStateOf("") }
    var clientQuery by rememberSaveable { mutableStateOf("") }

    var priority by rememberSaveable { mutableStateOf("Medium") }
    var selectedDate by rememberSaveable { mutableLongStateOf(date) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showClientSuggestions by remember { mutableStateOf(false) }
    var showCategorySuggestions by remember { mutableStateOf(false) }

    val dateFormat = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
    }

    // ───────────────── FILTERS ─────────────────
    val filteredClients by remember(clientQuery, uiState.networkEntities) {
        derivedStateOf {
            if (clientQuery.isBlank()) uiState.networkEntities.take(6)
            else uiState.networkEntities.filter {
                it.name.contains(clientQuery, true)
            }.take(8)
        }
    }

    val categories = uiState.workflowCategories.ifEmpty { WORK_CATEGORIES }

    val filteredCategories by remember(categoryQuery) {
        derivedStateOf {
            if (categoryQuery.isBlank()) categories.take(6)
            else categories.filter {
                it.contains(categoryQuery, true)
            }
        }
    }

    // ───────────────── DATE PICKER ─────────────────
    if (showDatePicker) {
        val state = rememberDatePickerState(selectedDate)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        selectedDate = it
                        onSetDate(it)
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = state)
        }
    }

    // ───────────────── SCAFFOLD ─────────────────
    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Create Project",
                subtitle = "Minimal workflow",
            )
        },

        bottomBar = {
            Surface(color = colors.background.copy(alpha = 0.98f)) {
                AppButton(
                    onClick = {
                        selectedClient?.let { client ->
                            val finalCategory =
                                selectedCategory.ifBlank { categoryQuery.ifBlank { "Other" } }

                            onSaveWork(
                                client.id,
                                title,
                                finalCategory,
                                "",
                                "Pending",
                                location,
                                priority,
                                0.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0,
                                0,
                                ""
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.screenPadding)
                        .navigationBarsPadding()
                        .height(52.dp),
                    enabled = selectedClient != null && title.isNotBlank() && !uiState.isSaving
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White
                        )
                    } else {
                        Text("Create Project", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenPadding)
                .padding(top = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {

            // ───────────── PROJECT SETUP ─────────────
            Section("Project Setup") {

                InputSearchTextField(
                    value = selectedClient?.name ?: clientQuery,
                    onValueChange = {
                        clientQuery = it
                        selectedClient = null
                        showClientSuggestions = true
                    },
                    placeholder = "Select client",
                    onClear = {
                        clientQuery = ""
                        selectedClient = null
                        showClientSuggestions = false
                    }
                )

                if (showClientSuggestions && selectedClient == null) {
                    SuggestionContainer {
                        Column {
                            filteredClients.forEach { client ->
                                SuggestionItem(
                                    suggestion = SuggestionItemData(
                                        id = client.id.toString(),
                                        title = client.name,
                                        subtitle = "Client",
                                        color = colors.primary
                                    ),
                                    onClick = {
                                        selectedClient = client
                                        clientQuery = client.name
                                        showClientSuggestions = false
                                    }
                                )
                            }
                        }
                    }
                }

                InputSearchTextField(
                    value = selectedCategory.ifBlank { categoryQuery },
                    onValueChange = {
                        categoryQuery = it
                        selectedCategory = ""
                        showCategorySuggestions = true
                    },
                    placeholder = "Category",
                    onClear = {
                        categoryQuery = ""
                        selectedCategory = ""
                        showCategorySuggestions = false
                    }
                )

                if (showCategorySuggestions && selectedCategory.isBlank()) {
                    SuggestionContainer {
                        Column {
                            filteredCategories.forEach { cat ->
                                SuggestionItem(
                                    suggestion = SuggestionItemData(
                                        id = cat,
                                        title = cat,
                                        subtitle = "Category",
                                        color = colors.primary
                                    ),
                                    onClick = {
                                        selectedCategory = cat
                                        categoryQuery = cat
                                        showCategorySuggestions = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // ───────────── DETAILS ─────────────
            Section("Details") {

                AppTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    placeholder = "Project title"
                )

                AppTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Location",
                    placeholder = "Work location"
                )

                AppCard(
                    modifier = Modifier.clickable { showDatePicker = true }
                ) {
                    Row(
                        Modifier.padding(spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CalendarToday,
                            null,
                            tint = colors.primary
                        )
                        Spacer(Modifier.width(spacing.sm))
                        Text(dateFormat.format(Date(selectedDate)))
                    }
                }
            }

            // ───────────── PRIORITY ─────────────
            Section("Priority") {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    listOf("Low", "Medium", "High", "Emergency").forEach { item ->
                        AppChip(
                            label = item,
                            selected = priority == item,
                            onClick = { priority = item }
                        )
                    }
                }
            }

            Spacer(Modifier.height(80.dp))
        }
    }
}

/* ───────────────── SECTION WRAPPER ───────────────── */

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val spacing = NexTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = NexTheme.colors.textSecondary
        )

        AppCard {
            Column(
                modifier = Modifier.padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                content()
            }
        }
    }
}

/* ───────────────── SUGGESTION CONTAINER ───────────────── */

@Composable
private fun SuggestionContainer(content: @Composable () -> Unit) {
    val spacing = NexTheme.spacing

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = spacing.sm),
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = NexTheme.colors.surface.copy(alpha = 0.95f),
        tonalElevation = 6.dp
    ) {
        Box(
            modifier = Modifier.heightIn(max = 240.dp)
        ) {
            content()
        }
    }
}
/* ───────────────── PREVIEW ───────────────── */

@Preview(showBackground = true)
@Composable
private fun AddWorkScreenPreview() {
    NexTrackTheme {
        AddWorkScreenContent(
            uiState = AddWorkUiState(
                networkEntities = listOf(
                    NetworkEntity(
                        id = 1,
                        name = "John Doe",
                        phone = "123456789",
                        relationshipType = "Client"
                    ),
                    NetworkEntity(
                        id = 2,
                        name = "Jane Smith",
                        phone = "987654321",
                        relationshipType = "Client"
                    )
                ),
                workflowCategories = listOf("Event", "CCTV", "Repair")
            ),
            onBack = {},
            onSetDate = {},
            onSaveWork = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
        )
    }
}
