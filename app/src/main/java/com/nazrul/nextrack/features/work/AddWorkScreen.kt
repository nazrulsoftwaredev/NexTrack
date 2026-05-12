package com.nazrul.nextrack.features.work

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.NexTheme
// Note: removed dependency on kotlinx.collections.immutable for compatibility
// ...existing code...
import java.text.NumberFormat

// ----------------------------------------------------
// OPTIMIZED DATA
// ----------------------------------------------------

private val WORK_CATEGORIES = listOf(
    "Event",
    "CCTV",
    "Repair",
    "Lighting",
    "Installation",
    "Other"
)

private val CATEGORY_COLORS = mapOf(
    "Event" to Color(0xFFFF6B6B),
    "CCTV" to Color(0xFF4ECDC4),
    "Repair" to Color(0xFFFFA500),
    "Lighting" to Color(0xFFFFD700),
    "Installation" to Color(0xFF6C5CE7),
    "Other" to Color(0xFF95A5A6)
)

// ----------------------------------------------------
// MAIN SCREEN
// ----------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkScreen(
    date: Long = System.currentTimeMillis(),
    onBack: () -> Unit,
    viewModel: AddWorkViewModel = hiltViewModel()
) {

    val uiState by viewModel.uiState.collectAsState()

    // Navigate back when save completes
    LaunchedEffect(uiState.savedSuccessfully) {
        if (uiState.savedSuccessfully) {
            onBack()
        }
    }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    // ----------------------------------------------------
    // STATE
    // ----------------------------------------------------

    var title by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }

    var budget by rememberSaveable { mutableStateOf("") }
    var advance by rememberSaveable { mutableStateOf("") }

    var selectedClient by remember {
        mutableStateOf<NetworkEntity?>(null)
    }

    var selectedCategory by rememberSaveable {
        mutableStateOf("Installation")
    }

    var priority by rememberSaveable {
        mutableStateOf("Medium")
    }

    var clientQuery by rememberSaveable {
        mutableStateOf("")
    }

    var categoryQuery by rememberSaveable {
        mutableStateOf("")
    }

    var showClientSuggestions by remember {
        mutableStateOf(false)
    }

    var showCategorySuggestions by remember {
        mutableStateOf(false)
    }

    val titleFocus = remember {
        FocusRequester()
    }

    // ----------------------------------------------------
    // OPTIMIZED FILTERING
    // ----------------------------------------------------

    val filteredClients by remember(
        clientQuery,
        uiState.networkEntities
    ) {

        derivedStateOf {

            val query = clientQuery.trim()

            when {

                query.isEmpty() -> {
                    uiState.networkEntities.take(6)
                }

                else -> {
                    uiState.networkEntities
                        .asSequence()
                        .filter {
                            it.name.contains(
                                query,
                                ignoreCase = true
                            )
                        }
                        .take(10)
                        .toList()
                }
            }
        }
    }

    val filteredCategories by remember(categoryQuery) {

        derivedStateOf {

            val query = categoryQuery.trim()

            when {

                query.isEmpty() -> {
                    WORK_CATEGORIES.take(6)
                }

                else -> {
                    WORK_CATEGORIES
                        .asSequence()
                        .filter {
                            it.contains(
                                query,
                                ignoreCase = true
                            )
                        }
                        .take(10)
                        .toList()
                }
            }
        }
    }

    // ----------------------------------------------------
    // FINANCIALS
    // ----------------------------------------------------

    val budgetValue = budget.toDoubleOrNull() ?: 0.0
    val advanceValue = advance.toDoubleOrNull() ?: 0.0

    val remaining = remember(
        budgetValue,
        advanceValue
    ) {
        budgetValue - advanceValue
    }

    // ----------------------------------------------------
    // UI
    // ----------------------------------------------------

    Scaffold(
        containerColor = colors.background,
        topBar = {

            AppTopBar(
                title = "Create Project",
                subtitle = "Professional workflow",
                navigationIcon = {

                    IconButton(
                        onClick = onBack
                    ) {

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
                tonalElevation = 10.dp,
                color = colors.background.copy(alpha = 0.96f)
            ) {

                Button(
                    onClick = {
                        selectedClient?.let { client ->
                            val income = budget.toDoubleOrNull() ?: 0.0
                            val advancePaid = advance.toDoubleOrNull() ?: 0.0
                            viewModel.saveWork(
                                networkEntityId = client.id,
                                title = title,
                                category = selectedCategory.ifEmpty { "Installation" },
                                description = "",
                                status = "Scheduled",
                                location = location,
                                priority = priority,
                                income = income,
                                advancePaid = advancePaid,
                                workerCost = 0.0,
                                equipmentCost = 0.0,
                                transportCost = 0.0,
                                progress = 0,
                                notes = ""
                            )
                        }
                    },

                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = 20.dp)
                        .height(60.dp),

                    shape = RoundedCornerShape(22.dp),

                    enabled = selectedClient != null &&
                            title.isNotBlank() && !uiState.isSaving
                ) {

                    if (uiState.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black)
                    } else {
                        Icon(
                            Icons.Default.RocketLaunch,
                            contentDescription = null
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            "Launch Project",
                            fontWeight = FontWeight.Bold
                        )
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
                .padding(top = 12.dp),

            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            // ----------------------------------------------------
            // CLIENT FIELD
            // ----------------------------------------------------

            SmartClientField(
                value = clientQuery,
                selectedClient = selectedClient,
                suggestions = filteredClients,
                expanded = showClientSuggestions,
                onValueChange = {
                    clientQuery = it
                    showClientSuggestions = true
                },
                onSelectClient = {

                    selectedClient = it
                    clientQuery = ""
                    showClientSuggestions = false
                },
                onRemoveClient = {
                    selectedClient = null
                }
            )

            // ----------------------------------------------------
            // CATEGORY FIELD
            // ----------------------------------------------------

            SmartCategoryField(
                value = categoryQuery,
                selectedCategory = selectedCategory,
                suggestions = filteredCategories,
                expanded = showCategorySuggestions,
                onValueChange = {
                    categoryQuery = it
                    showCategorySuggestions = true
                },
                onSelectCategory = {

                    selectedCategory = it
                    categoryQuery = ""
                    showCategorySuggestions = false

                    titleFocus.requestFocus()
                }
                ,
                onRemoveCategory = {
                    selectedCategory = ""
                }
            )

            // ----------------------------------------------------
            // TITLE
            // ----------------------------------------------------

            PremiumField(
                value = title,
                onValueChange = {
                    title = it
                },
                placeholder = "Project title",
                icon = Icons.Default.Work,
                modifier = Modifier.focusRequester(titleFocus)
            )

            // ----------------------------------------------------
            // PRIORITY
            // ----------------------------------------------------

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Text(
                    "Priority",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    listOf(
                        "Low",
                        "Medium",
                        "High",
                        "Emergency"
                    ).forEach { item ->

                        FilterChip(
                            selected = item == "Medium",
                            onClick = { },
                            label = {
                                Text(item)
                            }
                        )
                    }
                }
            }

            // ----------------------------------------------------
            // LOCATION
            // ----------------------------------------------------

            PremiumField(
                value = location,
                onValueChange = {
                    location = it
                },
                placeholder = "Venue or location",
                icon = Icons.Default.LocationOn
            )

            // ----------------------------------------------------
            // FINANCIAL
            // ----------------------------------------------------

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                PremiumField(
                    value = budget,
                    onValueChange = {

                        if (
                            it.all { char ->
                                char.isDigit() || char == '.'
                            }
                        ) {
                            budget = it
                        }
                    },
                    placeholder = "Budget",
                    icon = Icons.Default.AttachMoney,
                    modifier = Modifier.weight(1f)
                )

                PremiumField(
                    value = advance,
                    onValueChange = {

                        if (
                            it.all { char ->
                                char.isDigit() || char == '.'
                            }
                        ) {
                            advance = it
                        }
                    },
                    placeholder = "Advance",
                    icon = Icons.Default.Payments,
                    modifier = Modifier.weight(1f)
                )
            }

            // ----------------------------------------------------
            // REMAINING CARD
            // ----------------------------------------------------

            RemainingBalanceCard(
                remaining = remaining
            )

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

// ----------------------------------------------------
// CLIENT FIELD
// ----------------------------------------------------

@Composable
private fun SmartClientField(
    value: String,
    selectedClient: NetworkEntity?,
    suggestions: List<NetworkEntity>,
    expanded: Boolean,
    onValueChange: (String) -> Unit,
    onSelectClient: (NetworkEntity) -> Unit,
    onRemoveClient: () -> Unit
) {

    val colors = NexTheme.colors

    Column {

        SmartInlineField(
            value = value,
            placeholder = "Search client...",
            icon = Icons.Default.Person,
            chipText = selectedClient?.name,
            chipColor = NexTheme.colors.primary,
            onValueChange = onValueChange,
            onRemoveChip = onRemoveClient
        )

        AnimatedVisibility(
            visible = expanded && suggestions.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {

            SuggestionContainer {

                LazyColumn {

                    items(
                        items = suggestions,
                        key = { it.id }
                    ) { client ->

                        SuggestionRow(
                            title = client.name,
                            subtitle = "Client",
                            icon = Icons.Default.Person,
                            color = NexTheme.colors.primary,
                            onClick = {
                                onSelectClient(client)
                            }
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// CATEGORY FIELD
// ----------------------------------------------------

@Composable
private fun SmartCategoryField(
    value: String,
    selectedCategory: String,
    suggestions: List<String>,
    expanded: Boolean,
    onValueChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onRemoveCategory: (() -> Unit)? = null
) {

    Column {

        SmartInlineField(
            value = value,
            placeholder = "Search category...",
            icon = Icons.Default.LocalOffer,
            chipText = selectedCategory,
            chipColor = CATEGORY_COLORS[selectedCategory]
                ?: NexTheme.colors.primary,
            onValueChange = onValueChange,
            onRemoveChip = onRemoveCategory
        )

        AnimatedVisibility(
            visible = expanded && suggestions.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {

            SuggestionContainer {

                LazyColumn {

                    items(
                        items = suggestions,
                        key = { it }
                    ) { category ->

                        SuggestionRow(
                            title = category,
                            subtitle = "Category",
                            icon = Icons.Default.LocalOffer,
                            color = CATEGORY_COLORS[category]
                                ?: NexTheme.colors.primary,
                            onClick = {
                                onSelectCategory(category)
                            }
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// INLINE FIELD
// ----------------------------------------------------

@Composable
private fun SmartInlineField(
    value: String,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    chipText: String?,
    chipColor: Color,
    onValueChange: (String) -> Unit,
    onRemoveChip: (() -> Unit)? = null
) {

    val colors = NexTheme.colors

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surface.copy(alpha = 0.75f),
        border = BorderStroke(
            1.dp,
            Color.White.copy(alpha = 0.04f)
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),

            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                icon,
                contentDescription = null,
                tint = colors.textMuted
            )

            Spacer(modifier = Modifier.width(10.dp))

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,

                textStyle = TextStyle(
                    color = colors.textPrimary
                ),

                modifier = Modifier.weight(1f),

                decorationBox = { innerTextField ->

                    Box {

                        if (value.isEmpty()) {

                            if (!chipText.isNullOrEmpty()) {
                                // Show selected item as full text inside the field and provide a small remove icon
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        chipText,
                                        color = colors.textPrimary,
                                        style = MaterialTheme.typography.bodyLarge
                                    )

                                    if (onRemoveChip != null) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove",
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { onRemoveChip() },
                                            tint = chipColor
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    placeholder,
                                    color = colors.textMuted
                                )
                            }
                        }

                        innerTextField()
                    }
                }
            )
        }
    }
}

// ----------------------------------------------------
// INLINE CHIP
// ----------------------------------------------------

@Composable
private fun InlineChip(
    text: String,
    color: Color,
    onRemove: (() -> Unit)? = null
) {

    Surface(
        shape = RoundedCornerShape(100.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(
            1.dp,
            color.copy(alpha = 0.2f)
        )
    ) {

        Row(
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 6.dp
            ),

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Text(
                text = text,
                color = color,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )

            if (onRemove != null) {

                Icon(
                    Icons.Default.Close,
                    contentDescription = null,

                    modifier = Modifier
                        .size(14.dp)
                        .clickable {
                            onRemove()
                        },

                    tint = color
                )
            }
        }
    }
}

// ----------------------------------------------------
// SUGGESTION CONTAINER
// ----------------------------------------------------

@Composable
private fun SuggestionContainer(
    content: @Composable () -> Unit
) {

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),

        shape = RoundedCornerShape(22.dp),

        color = NexTheme.colors.surface.copy(alpha = 0.95f),

        tonalElevation = 10.dp
    ) {

        Box(
            modifier = Modifier.heightIn(max = 300.dp)
        ) {
            content()
        }
    }
}

// ----------------------------------------------------
// SUGGESTION ROW
// ----------------------------------------------------

@Composable
private fun SuggestionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = null
            ) {
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),

        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),

            contentAlignment = Alignment.Center
        ) {

            Icon(
                icon,
                contentDescription = null,
                tint = color
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = NexTheme.colors.textMuted
            )
        }

        Icon(
            Icons.Default.NorthWest,
            contentDescription = null,
            tint = NexTheme.colors.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ----------------------------------------------------
// PREMIUM FIELD
// ----------------------------------------------------

@Composable
private fun PremiumField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {

    val colors = NexTheme.colors

    Surface(
        modifier = modifier.fillMaxWidth(),

        shape = RoundedCornerShape(24.dp),

        color = colors.surface.copy(alpha = 0.75f),

        border = BorderStroke(
            1.dp,
            Color.White.copy(alpha = 0.04f)
        )
    ) {

        Row(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 16.dp
            ),

            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                icon,
                contentDescription = null,
                tint = colors.textMuted
            )

            Spacer(modifier = Modifier.width(12.dp))

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,

                textStyle = TextStyle(
                    color = colors.textPrimary
                ),

                modifier = Modifier.fillMaxWidth(),

                decorationBox = { innerTextField ->

                    Box {

                        if (value.isEmpty()) {

                            Text(
                                placeholder,
                                color = colors.textMuted
                            )
                        }

                        innerTextField()
                    }
                }
            )
        }
    }
}

// ----------------------------------------------------
// BALANCE CARD
// ----------------------------------------------------

@Composable
private fun RemainingBalanceCard(
    remaining: Double
) {

    val colors = NexTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(24.dp),

        color = NexTheme.colors.primary.copy(alpha = 0.08f),

        border = BorderStroke(
            1.dp,
            NexTheme.colors.primary.copy(alpha = 0.12f)
        )
    ) {

        Row(
            modifier = Modifier.padding(18.dp),

            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = NexTheme.colors.primary
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column {

                Text(
                    "Remaining Balance",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )

                Text(
                    "৳ ${
                        NumberFormat
                            .getNumberInstance()
                            .format(remaining)
                    }",

                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }
        }
    }
}