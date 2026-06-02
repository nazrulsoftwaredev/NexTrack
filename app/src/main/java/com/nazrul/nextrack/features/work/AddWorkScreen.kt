package com.nazrul.nextrack.features.work

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.components.AppChip
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.SuggestionItem
import com.nazrul.nextrack.core.ui.components.SuggestionItemData
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.textField.SearchSuggestionTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import com.nazrul.nextrack.ui.shell.AppShellState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.features.common.WalletSmallCard
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items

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
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)

    LaunchedEffect(uiState.savedSuccessfully) {
        if (uiState.savedSuccessfully) currentOnBack()
    }

    AddWorkScreenContent(
        date = date,
        uiState = uiState,
        wallets = wallets,
        onBack = onBack,
        onSetDate = viewModel::setDate,
        onSaveWork = { networkEntityId, title, category, description, status, location, priority, income, advancePaid, workerCost, equipmentCost, transportCost, progress, notes, walletId ->
            viewModel.saveWork(
                networkEntityId = networkEntityId,
                title = title,
                category = category,
                description = description,
                status = status,
                location = location,
                priority = priority,
                income = income,
                advancePaid = advancePaid,
                workerCost = workerCost,
                equipmentCost = equipmentCost,
                transportCost = transportCost,
                progress = progress,
                notes = notes,
                walletId = walletId
            )
        },
        shellState = shellState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWorkScreenContent(
    date: Long = System.currentTimeMillis(),
    uiState: AddWorkUiState,
    wallets: List<Wallet>,
    onBack: () -> Unit,
    onSetDate: (Long) -> Unit,
    onSaveWork: (
        networkEntityId: Long, title: String, category: String, description: String, status: String, location: String, priority: String, income: Double, advancePaid: Double, workerCost: Double, equipmentCost: Double, transportCost: Double, progress: Int, notes: String, walletId: Long?
    ) -> Unit,
    shellState: AppShellState? = null
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var title by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var advancePaid by rememberSaveable { mutableStateOf("") }
    var budget by rememberSaveable { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf<Wallet?>(null) }
    var notes by rememberSaveable { mutableStateOf("") }

    var selectedClient by remember { mutableStateOf<NetworkEntity?>(null) }

    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var categoryQuery by rememberSaveable { mutableStateOf("") }

    var clientQuery by rememberSaveable { mutableStateOf("") }

    var priority by rememberSaveable { mutableStateOf("Medium") }

    var selectedDate by rememberSaveable {
        mutableLongStateOf(date)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showClientSuggestions by remember { mutableStateOf(false) }
    var showCategorySuggestions by remember { mutableStateOf(false) }
    var showLocationSuggestions by remember { mutableStateOf(false) }

    val dateFormat = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
    }

    val categories = uiState.workflowCategories.ifEmpty {
        WORK_CATEGORIES
    }

    val filteredClients by remember(
        clientQuery, uiState.networkEntities
    ) {
        derivedStateOf {
            val query = clientQuery.trim().lowercase(Locale.getDefault())
            if (query.isBlank()) {
                uiState.networkEntities.take(6)
            } else {
                uiState.networkEntities.filter {
                    it.name.lowercase(Locale.getDefault()).contains(query)
                }.take(8)
            }
        }
    }

    val filteredCategories by remember(categoryQuery) {
        derivedStateOf {
            val query = categoryQuery.trim().lowercase(Locale.getDefault())
            if (query.isBlank()) {
                categories.take(6)
            } else {
                categories.filter {
                    it.lowercase(Locale.getDefault()).startsWith(query)
                }
            }
        }
    }

    val filteredLocations by remember(location, uiState.pastLocations) {
        derivedStateOf {
            val query = location.trim().lowercase(Locale.getDefault())
            if (query.isBlank()) {
                uiState.pastLocations.take(6)
            } else {
                uiState.pastLocations.filter {
                    it.lowercase(Locale.getDefault()).startsWith(query)
                }.take(8)
            }
        }
    }

    if (showDatePicker) {

        val state = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate
        )

        DatePickerDialog(onDismissRequest = {
            showDatePicker = false
        }, confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        selectedDate = it
                        onSetDate(it)
                    }
                    showDatePicker = false
                }) {
                Text("Save")
            }
        }, dismissButton = {
            TextButton(
                onClick = {
                    showDatePicker = false
                }) {
                Text("Cancel")
            }
        }) {
            DatePicker(state = state)
        }
    }

    NexTrackScaffold(
        topBar = {

            AppTopBar(
                title = "Create Project",
                subtitle = "Professional workflow tracking",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = colors.textPrimary
                        )
                    }
                },
                forceShowProfile = false,
                userInitials = shellState?.userInitials ?: "U",
                userPhotoUrl = shellState?.userPhotoUrl,
                onProfileClick = shellState?.onProfileClick ?: {})
        },

        bottomBar = {

            Surface(
                color = colors.surface,
                tonalElevation = 10.dp,
                shadowElevation = 12.dp,
                modifier = Modifier.imePadding()
            ) {

                AppButton(
                    text = if (uiState.isSaving) "Creating..."
                    else "Create Project",
                    onClick = {
                        val titleTrimmed = title.trim()
                        val categoryValue = selectedCategory.ifBlank { categoryQuery }.trim()
                        val client = selectedClient
                        val budgetVal = budget.toDoubleOrNull() ?: 0.0
                        val advanceVal = advancePaid.toDoubleOrNull() ?: 0.0

                        if (titleTrimmed.isBlank()) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Project title is required")
                        } else if (client == null) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please select a client from suggestions")
                        } else if (categoryValue.isBlank()) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Project category is required")
                        } else if (budget.isNotEmpty() && budget.toDoubleOrNull() == null) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please enter a valid numeric budget")
                        } else if (budgetVal < 0) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Budget cannot be negative")
                        } else if (advancePaid.isNotEmpty() && advancePaid.toDoubleOrNull() == null) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please enter a valid numeric advance payment")
                        } else if (advanceVal < 0) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Advance payment cannot be negative")
                        } else if (advanceVal > 0 && selectedWallet == null) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please select a payment wallet for the advance payment")
                        } else if (advanceVal > budgetVal && budgetVal > 0.0) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Advance payment cannot be greater than the budget")
                        } else {
                            onSaveWork(
                                client.id,
                                titleTrimmed,
                                categoryValue,
                                "",
                                "Pending",
                                location.trim(),
                                priority,
                                budgetVal,
                                advanceVal,
                                0.0,
                                0.0,
                                0.0,
                                0,
                                notes.trim(),
                                selectedWallet?.id
                            )
                        }
                    },
                    enabled = !uiState.isSaving,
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
                .padding(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(
                spacing.lg
            )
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
                color = colors.primary.copy(alpha = 0.08f)
            ) {

                Column(
                    modifier = Modifier.padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md)
                ) {

                    Text(
                        text = "New Workflow Project",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )

                    Text(
                        text = "Organize work, track payments and manage milestones professionally.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(
                            spacing.sm
                        )
                    ) {

                        AppChip(
                            label = priority, selected = true, onClick = {})

                        AppChip(
                            label = dateFormat.format(
                                Date(selectedDate)
                            ), selected = false, onClick = {
                                showDatePicker = true
                            })
                    }
                }
            }

            /**
             * PROJECT INFO
             */
            ModernSection(
                title = "PROJECT INFORMATION"
            ) {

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
                                    subtitle = "",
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
            ModernSection(
                title = "FINANCIALS"
            ) {

                AppTextField(
                    value = budget,
                    onValueChange = {
                        if (it.all { char ->
                                char.isDigit() || char == '.'
                            }) {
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
                        if (it.all { char ->
                                char.isDigit() || char == '.'
                            }) {
                            advancePaid = it
                            if ((it.toDoubleOrNull() ?: 0.0) == 0.0) {
                                selectedWallet = null
                            }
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

                val advanceAmount = advancePaid.toDoubleOrNull() ?: 0.0
                if (advanceAmount > 0.0 && wallets.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(spacing.xs))
                    Text(
                        text = "Receive Advance in Wallet *",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(wallets) { wallet ->
                            WalletSmallCard(
                                wallet = wallet,
                                isSelected = selectedWallet?.id == wallet.id,
                                onClick = {
                                    selectedWallet = if (selectedWallet?.id == wallet.id) null else wallet
                                }
                            )
                        }
                    }
                }
            }

            /**
             * PRIORITY
             */
            ModernSection(
                title = "PRIORITY"
            ) {

                @OptIn(ExperimentalLayoutApi::class) FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    maxItemsInEachRow = 3
                ) {

                    listOf(
                        "Low", "Medium", "High", "Emergency"
                    ).forEach { item ->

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
            ModernSection(
                title = "ADDITIONAL NOTES"
            ) {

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
                modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(
                    spacing.md
                ), content = content
            )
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
                        id = 1, name = "John Doe", phone = "123456789", relationshipType = "Client"
                    ), NetworkEntity(
                        id = 2,
                        name = "Jane Smith",
                        phone = "987654321",
                        relationshipType = "Client"
                    )
                ), workflowCategories = listOf("Event", "CCTV", "Repair")
            ),
            wallets = emptyList(),
            onBack = {},
            onSetDate = {},
            onSaveWork = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> })
    }
}
