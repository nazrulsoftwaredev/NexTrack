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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.NexTheme
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

private val WORK_CATEGORIES = listOf("Event", "CCTV", "Repair", "Lighting", "Installation", "Other")

private val CATEGORY_COLORS = mapOf(
    "Event" to Color(0xFFFF6B6B), "CCTV" to Color(0xFF4ECDC4), "Repair" to Color(0xFFFFA500),
    "Lighting" to Color(0xFFFFD700), "Installation" to Color(0xFF6C5CE7), "Other" to Color(0xFF95A5A6)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkScreen(
    date: Long = System.currentTimeMillis(),
    onBack: () -> Unit,
    viewModel: AddWorkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.savedSuccessfully) { if (uiState.savedSuccessfully) onBack() }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    // State
    var title by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var budget by rememberSaveable { mutableStateOf("") }
    var advance by rememberSaveable { mutableStateOf("") }
    var selectedClient by remember { mutableStateOf<NetworkEntity?>(null) }
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf("Medium") }
    var selectedDate by rememberSaveable { mutableLongStateOf(date) }
    var clientQuery by rememberSaveable { mutableStateOf("") }
    var categoryQuery by rememberSaveable { mutableStateOf("") }
    var showClientSuggestions by remember { mutableStateOf(false) }
    var showCategorySuggestions by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    // Filtering
    val filteredClients by remember(clientQuery, uiState.networkEntities) {
        derivedStateOf {
            val q = clientQuery.trim()
            if (q.isEmpty()) uiState.networkEntities.take(6)
            else uiState.networkEntities.filter { it.name.contains(q, ignoreCase = true) }.take(10)
        }
    }

    val filteredCategories by remember(categoryQuery, uiState.workflowCategories) {
        derivedStateOf {
            val q = categoryQuery.trim()
            val cats = uiState.workflowCategories.ifEmpty { WORK_CATEGORIES }
            if (q.isEmpty()) cats.take(6) else cats.filter { it.contains(q, ignoreCase = true) }.take(10)
        }
    }

    val remaining = remember(budget, advance) { (budget.toDoubleOrNull() ?: 0.0) - (advance.toDoubleOrNull() ?: 0.0) }

    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = { datePickerState.selectedDateMillis?.let { selectedDate = it; viewModel.setDate(it) }; showDatePicker = false }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = datePickerState) }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            AppTopBar(title = "Create Project", subtitle = "Professional workflow", navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary) }
            })
        },
        bottomBar = {
            Surface(tonalElevation = 10.dp, color = colors.background.copy(alpha = 0.96f)) {
                Button(
                    onClick = {
                        selectedClient?.let { client ->
                            val finalCategory = if (selectedCategory.isNotEmpty()) selectedCategory 
                                              else categoryQuery.trim().ifEmpty { "Other" }
                            viewModel.saveWork(
                                networkEntityId = client.id, title = title,
                                category = finalCategory, description = "",
                                status = "Pending", location = "", priority = "Medium",
                                income = budget.toDoubleOrNull() ?: 0.0, advancePaid = advance.toDoubleOrNull() ?: 0.0,
                                workerCost = 0.0, equipmentCost = 0.0, transportCost = 0.0, progress = 0, notes = ""
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 20.dp).navigationBarsPadding().height(56.dp),
                    shape = RoundedCornerShape(22.dp),
                    enabled = selectedClient != null && title.isNotBlank() && !uiState.isSaving
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black)
                    } else {
                        Icon(Icons.Default.RocketLaunch, null); Spacer(Modifier.width(8.dp))
                        Text("Launch Project", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = spacing.screenPadding).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Date Selector
            Surface(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(24.dp),
                color = colors.surface.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, null, tint = NexTheme.colors.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Project Date", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(dateFormat.format(Date(selectedDate)), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.Edit, null, tint = colors.textMuted, modifier = Modifier.size(16.dp))
                }
            }

            // Client
            SmartClientField(clientQuery, selectedClient, filteredClients, showClientSuggestions,
                onValueChange = { clientQuery = it; showClientSuggestions = true },
                onSelectClient = { selectedClient = it; clientQuery = ""; showClientSuggestions = false },
                onRemoveClient = { selectedClient = null })

            // Category
            SmartCategoryField(categoryQuery, selectedCategory, filteredCategories, showCategorySuggestions,
                onValueChange = { categoryQuery = it; showCategorySuggestions = true },
                onSelectCategory = { selectedCategory = it; categoryQuery = ""; showCategorySuggestions = false },
                onRemoveCategory = { selectedCategory = "" })

            // Title
            PremiumField(value = title, onValueChange = { title = it }, placeholder = "Project title", icon = Icons.Default.Work)

            // Priority
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Priority", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Medium", "High", "Emergency").forEach { item ->
                        FilterChip(
                            selected = priority == item,
                            onClick = { priority = item },
                            label = { Text(item, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (item) { "Emergency" -> Color(0xFFFF4444); "High" -> Color(0xFFFF8800); else -> NexTheme.colors.primary }.copy(alpha = 0.15f),
                                selectedLabelColor = when (item) { "Emergency" -> Color(0xFFFF4444); "High" -> Color(0xFFFF8800); else -> NexTheme.colors.primary }
                            )
                        )
                    }
                }
            }

            // Location
            PremiumField(value = location, onValueChange = { location = it }, placeholder = "Venue or location", icon = Icons.Default.LocationOn)

            // Financial
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PremiumField(value = budget, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) budget = it }, placeholder = "Budget", icon = Icons.Default.AttachMoney, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                PremiumField(value = advance, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) advance = it }, placeholder = "Advance", icon = Icons.Default.Payments, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
            }

            RemainingBalanceCard(remaining)
            Spacer(Modifier.height(80.dp))
        }
    }
}

// --- Reusable Components ---

@Composable
private fun SmartClientField(value: String, selectedClient: NetworkEntity?, suggestions: List<NetworkEntity>, expanded: Boolean, onValueChange: (String) -> Unit, onSelectClient: (NetworkEntity) -> Unit, onRemoveClient: () -> Unit) {
    Column {
        SmartInlineField(value, "Search client...", Icons.Default.Person, selectedClient?.name, NexTheme.colors.primary, onValueChange, onRemoveClient)
        AnimatedVisibility(expanded && suggestions.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            SuggestionContainer {
                LazyColumn { items(suggestions, key = { it.id }) { SuggestionRow(it.name, "Client", Icons.Default.Person, NexTheme.colors.primary) { onSelectClient(it) } } }
            }
        }
    }
}

@Composable
private fun SmartCategoryField(value: String, selectedCategory: String, suggestions: List<String>, expanded: Boolean, onValueChange: (String) -> Unit, onSelectCategory: (String) -> Unit, onRemoveCategory: () -> Unit) {
    Column {
        SmartInlineField(value, "Search category...", Icons.Default.LocalOffer, selectedCategory.takeIf { it.isNotEmpty() }, CATEGORY_COLORS[selectedCategory] ?: NexTheme.colors.primary, onValueChange, onRemoveCategory)
        AnimatedVisibility(expanded && suggestions.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            SuggestionContainer {
                LazyColumn { items(suggestions, key = { it }) { cat -> SuggestionRow(cat, "Category", Icons.Default.LocalOffer, CATEGORY_COLORS[cat] ?: NexTheme.colors.primary) { onSelectCategory(cat) } } }
            }
        }
    }
}

@Composable
private fun SmartInlineField(value: String, placeholder: String, icon: ImageVector, chipText: String?, chipColor: Color, onValueChange: (String) -> Unit, onRemoveChip: (() -> Unit)?) {
    val colors = NexTheme.colors
    val focusRequester = remember { FocusRequester() }
    
    Surface(
        shape = RoundedCornerShape(24.dp), 
        color = colors.surface.copy(alpha = 0.75f), 
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f)),
        onClick = { focusRequester.requestFocus() }
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = colors.textMuted)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty() && !chipText.isNullOrEmpty()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(chipText, color = colors.textPrimary, style = MaterialTheme.typography.bodyLarge)
                        if (onRemoveChip != null) Icon(Icons.Default.Close, "Remove", Modifier.size(18.dp).clickable { onRemoveChip() }, tint = chipColor)
                    }
                } else {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = MaterialTheme.typography.bodyLarge.fontSize),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        decorationBox = { inner ->
                            Box {
                                if (value.isEmpty()) {
                                    Text(placeholder, color = colors.textMuted, style = MaterialTheme.typography.bodyLarge)
                                }
                                inner()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val colors = NexTheme.colors
    val focusRequester = remember { FocusRequester() }
    Surface(
        modifier = modifier.fillMaxWidth(), 
        shape = RoundedCornerShape(24.dp), 
        color = colors.surface.copy(alpha = 0.75f), 
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f)),
        onClick = { focusRequester.requestFocus() }
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = colors.textMuted)
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = colors.textPrimary, fontSize = MaterialTheme.typography.bodyLarge.fontSize),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(placeholder, color = colors.textMuted, style = MaterialTheme.typography.bodyLarge)
                        }
                        inner()
                    }
                }
            )
        }
    }
}

@Composable
private fun RemainingBalanceCard(remaining: Double) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = NexTheme.colors.primary.copy(alpha = 0.08f), border = BorderStroke(1.dp, NexTheme.colors.primary.copy(alpha = 0.12f))) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AccountBalanceWallet, null, tint = NexTheme.colors.primary); Spacer(Modifier.width(14.dp))
            Column {
                Text("Remaining Balance", style = MaterialTheme.typography.labelMedium, color = NexTheme.colors.textSecondary)
                Text("৳ ${NumberFormat.getNumberInstance().format(remaining)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = NexTheme.colors.textPrimary)
            }
        }
    }
}

@Composable
private fun SuggestionContainer(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(top = 8.dp), shape = RoundedCornerShape(22.dp), color = NexTheme.colors.surface.copy(alpha = 0.95f), tonalElevation = 10.dp) {
        Box(Modifier.heightIn(max = 250.dp)) { content() }
    }
}

@Composable
private fun SuggestionRow(title: String, subtitle: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = color, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold); Text(subtitle, style = MaterialTheme.typography.labelMedium, color = NexTheme.colors.textMuted) }
    }
}
