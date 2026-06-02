package com.nazrul.nextrack.features.work.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppChip
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.SuggestionItem
import com.nazrul.nextrack.core.ui.components.SuggestionItemData
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.textField.SearchSuggestionTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WORK_CATEGORIES = listOf(
    "Event", "CCTV", "Repair", "Lighting", "Installation", "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectScreen(
    onBack: () -> Unit,
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {
    val project by viewModel.project.collectAsStateWithLifecycle()
    val allClients by viewModel.allClients.collectAsStateWithLifecycle()
    val pastLocations by viewModel.pastLocations.collectAsStateWithLifecycle()
    val workflowCategories by viewModel.workflowCategories.collectAsStateWithLifecycle()

    EditProjectScreenContent(
        project = project,
        allClients = allClients,
        pastLocations = pastLocations,
        workflowCategories = workflowCategories,
        onBack = onBack,
        onSaveChanges = { updatedProject ->
            viewModel.updateProject(updatedProject)
            onBack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProjectScreenContent(
    project: WorkLog?,
    allClients: List<NetworkEntity>,
    pastLocations: List<String>,
    workflowCategories: List<String>,
    onBack: () -> Unit,
    onSaveChanges: (WorkLog) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var title by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var budget by rememberSaveable { mutableStateOf("") }
    var advancePaid by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    var selectedClient by remember { mutableStateOf<NetworkEntity?>(null) }
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var categoryQuery by rememberSaveable { mutableStateOf("") }
    var clientQuery by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf("Medium") }

    var showClientSuggestions by remember { mutableStateOf(false) }
    var showCategorySuggestions by remember { mutableStateOf(false) }
    var showLocationSuggestions by remember { mutableStateOf(false) }

    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(project, allClients) {
        project?.let { p ->
            if (!initialized) {
                title = p.title
                categoryQuery = p.category
                selectedCategory = p.category
                location = p.location
                priority = p.priority
                notes = p.notes
                budget = if (p.income > 0.0) p.income.toString() else ""
                advancePaid = if (p.advancePaid > 0.0) p.advancePaid.toString() else ""

                // Find matching client
                val matchingClient = allClients.find { it.id == p.networkEntityId }
                if (matchingClient != null) {
                    selectedClient = matchingClient
                    clientQuery = matchingClient.name
                }
                initialized = true
            }
        }
    }

    val categories = workflowCategories.ifEmpty {
        WORK_CATEGORIES
    }

    val filteredClients by remember(clientQuery, allClients) {
        derivedStateOf {
            if (clientQuery.isBlank()) {
                allClients.take(6)
            } else {
                allClients.filter {
                    it.name.contains(clientQuery, true)
                }.take(8)
            }
        }
    }

    val filteredCategories by remember(categoryQuery) {
        derivedStateOf {
            if (categoryQuery.isBlank()) {
                categories.take(6)
            } else {
                categories.filter {
                    it.contains(categoryQuery, true)
                }
            }
        }
    }

    val filteredLocations by remember(location, pastLocations) {
        derivedStateOf {
            if (location.isBlank()) pastLocations.take(6)
            else pastLocations.filter { it.contains(location, true) }.take(8)
        }
    }

    val dateFormat = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Edit Project",
                subtitle = project?.title ?: "Update project details",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = colors.textPrimary
                        )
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
                    text = "Save Changes",
                    onClick = {
                        project?.let { p ->
                            selectedClient?.let { client ->
                                val updatedBudget = budget.toDoubleOrNull() ?: 0.0
                                val updatedAdvance = advancePaid.toDoubleOrNull() ?: 0.0
                                
                                val finalStatus = if (updatedAdvance > 0.0) "Confirmed" else p.status
                                onSaveChanges(
                                    p.copy(
                                        networkEntityId = client.id,
                                        title = title,
                                        category = selectedCategory.ifBlank {
                                            categoryQuery.ifBlank { "Other" }
                                        },
                                        location = location,
                                        priority = priority,
                                        income = updatedBudget,
                                        advancePaid = updatedAdvance,
                                        paidAmount = if (p.paidAmount < updatedAdvance) updatedAdvance else p.paidAmount,
                                        status = finalStatus,
                                        notes = notes
                                    )
                                )
                            }
                        }
                    },
                    enabled = title.isNotBlank() && selectedClient != null && project != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = spacing.lg, vertical = spacing.md
                        )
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

            /**
             * HERO CARD
             */
            project?.let { p ->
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
                            text = "Modify project parameters",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            AppChip(
                                label = priority, selected = true, onClick = {}
                            )
                            AppChip(
                                label = dateFormat.format(Date(p.date)), selected = false, onClick = {}
                            )
                        }
                    }
                }
            }

            /**
             * PROJECT INFO
             */
            ModernSection(title = "PROJECT INFORMATION") {
                AppTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Project Title",
                    placeholder = "Enter project title",
                )

                SearchSuggestionTextField(
                    value = selectedClient?.name ?: clientQuery,
                    onValueChange = {
                        clientQuery = it
                        selectedClient = null
                        showClientSuggestions = true
                    },
                    label = "Client Name",
                    placeholder = "Enter client name",
                    showSuggestions = showClientSuggestions && selectedClient == null,
                    onSuggestionsDismiss = { showClientSuggestions = false },
                    suggestions = {
                        filteredClients.forEach { client ->
                            SuggestionItem(
                                suggestion = SuggestionItemData(
                                    id = client.id.toString(),
                                    title = client.name,
                                    subtitle = "Client",
                                    color = colors.primary
                                ), onClick = {
                                    selectedClient = client
                                    clientQuery = client.name
                                    showClientSuggestions = false
                                })
                        }
                    })

                SearchSuggestionTextField(
                    value = selectedCategory.ifBlank { categoryQuery },
                    onValueChange = {
                        categoryQuery = it
                        selectedCategory = ""
                        showCategorySuggestions = true
                    },
                    label = "Work Category",
                    placeholder = "Select Work Category",
                    showSuggestions = showCategorySuggestions && selectedCategory.isBlank(),
                    onSuggestionsDismiss = { showCategorySuggestions = false },
                    suggestions = {
                        filteredCategories.forEach { category ->
                            SuggestionItem(
                                suggestion = SuggestionItemData(
                                    id = category,
                                    title = category,
                                    subtitle = "Category",
                                    color = colors.primary
                                ), onClick = {
                                    selectedCategory = category
                                    categoryQuery = category
                                    showCategorySuggestions = false
                                })
                        }
                    })

                SearchSuggestionTextField(
                    value = location,
                    onValueChange = {
                        location = it
                        showLocationSuggestions = true
                    },
                    label = "Location",
                    placeholder = "Project location",
                    showSuggestions = showLocationSuggestions && filteredLocations.isNotEmpty(),
                    onSuggestionsDismiss = { showLocationSuggestions = false },
                    suggestions = {
                        filteredLocations.forEach { loc ->
                            SuggestionItem(
                                suggestion = SuggestionItemData(
                                    id = loc,
                                    title = loc,
                                    subtitle = "Past location",
                                    color = colors.primary
                                ), onClick = {
                                    location = loc
                                    showLocationSuggestions = false
                                })
                        }
                    })
            }

            /**
             * FINANCIALS
             */
            ModernSection(title = "FINANCIALS") {
                AppTextField(
                    value = budget,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() || char == '.' }) {
                            budget = it
                        }
                    },
                    label = "Total Budget",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    leadingIcon = {
                        Icon(
                            Icons.Default.Payments, null, tint = colors.success
                        )
                    })

                AppTextField(
                    value = advancePaid,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() || char == '.' }) {
                            advancePaid = it
                        }
                    },
                    label = "Advance Payment",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    leadingIcon = {
                        Icon(
                            Icons.Default.Payments, null, tint = colors.success
                        )
                    })
            }

            /**
             * PRIORITY
             */
            ModernSection(title = "PRIORITY") {
                @OptIn(ExperimentalLayoutApi::class) FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    maxItemsInEachRow = 3
                ) {
                    listOf("Low", "Medium", "High", "Emergency").forEach { item ->
                        FilterChip(
                            selected = priority == item, onClick = {
                                priority = item
                            }, label = {
                                Text(item)
                            }, modifier = Modifier.padding(bottom = spacing.xs)
                        )
                    }
                }
            }

            /**
             * NOTES
             */
            ModernSection(title = "ADDITIONAL NOTES") {
                AppTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                    },
                    label = "Notes",
                    placeholder = "Write additional instructions...",
                    singleLine = false,
                    modifier = Modifier.heightIn(min = 120.dp),
                    leadingIcon = {
                        Icon(
                            Icons.Default.Description, null, tint = colors.primary
                        )
                    })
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
        modifier = Modifier.padding(
            horizontal = spacing.screenPadding
        ), verticalArrangement = Arrangement.spacedBy(
            spacing.md
        )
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

/* ───────────────── PREVIEW ───────────────── */

@Preview(showBackground = true)
@Composable
private fun EditProjectScreenPreview() {
    NexTrackTheme {
        EditProjectScreenContent(
            project = WorkLog(
                id = 1,
                networkEntityId = 1,
                title = "Preview Project",
                category = "CCTV",
                description = "Setup cameras",
                date = System.currentTimeMillis(),
                status = "In Progress",
                location = "Dhaka",
                priority = "High"
            ),
            allClients = listOf(
                NetworkEntity(
                    id = 1, name = "John Doe", phone = "123456789", relationshipType = "Client"
                ), NetworkEntity(
                    id = 2,
                    name = "Jane Smith",
                    phone = "987654321",
                    relationshipType = "Client"
                )
            ),
            pastLocations = listOf("Dhaka", "Chittagong"),
            workflowCategories = listOf("Event", "CCTV", "Repair"),
            onBack = {},
            onSaveChanges = {}
        )
    }
}
