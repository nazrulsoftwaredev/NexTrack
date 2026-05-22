package com.nazrul.nextrack.features.work.workflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.WorkflowTemplate
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.textField.AppTextField

enum class WorkflowSortMode(val label: String) {
    RECENT("Recent"), NAME("Name"), STEPS("Steps"), CATEGORY("Category")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WorkflowSettingsScreen(
    onBack: () -> Unit,
    viewModel: WorkflowViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val templates by viewModel.templates.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var templateToDelete by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var longPressedTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var viewingTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(WorkflowSortMode.RECENT) }
    var showContent by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { showContent = true }

    val filteredTemplates = remember(templates, searchQuery, sortMode) {
        val filtered = if (searchQuery.isBlank()) templates
        else templates.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true)
        }
        when (sortMode) {
            WorkflowSortMode.RECENT -> filtered
            WorkflowSortMode.NAME -> filtered.sortedBy { it.name.lowercase() }
            WorkflowSortMode.STEPS -> filtered.sortedByDescending { it.steps.size }
            WorkflowSortMode.CATEGORY -> filtered.sortedBy { it.category.lowercase() }
        }
    }

    val categories = remember(templates) { templates.map { it.category }.distinct().sorted() }

    NexTrackScaffold(
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = spacing.lg)) {
                com.nazrul.nextrack.core.ui.components.AppFAB(
                    onClick = { showAddSheet = true },
                    icon = Icons.Default.Add,
                    label = "Add Workflow"
                )
            }
        },
        topBar = {
            AppTopBar(
                title = "Workflows",
                subtitle = "${templates.size} templates",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddSheet = true }) {
                        Icon(Icons.Rounded.Add, "Add", tint = colors.primary)
                    }
                }
            )
        }
    ) { padding ->
        if (templates.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyWorkflowsState(onAdd = { showAddSheet = true })
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                // Sort chips
                item(key = "sort") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spacing.xl),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        items(WorkflowSortMode.entries) { mode ->
                            FilterChip(
                                selected = sortMode == mode,
                                onClick = { sortMode = mode },
                                label = { Text(mode.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primary.copy(alpha = 0.15f),
                                    selectedLabelColor = colors.primary,
                                    containerColor = colors.surface,
                                    labelColor = colors.textSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = Color.Transparent,
                                    selectedBorderColor = colors.primary.copy(alpha = 0.3f),
                                    enabled = true, selected = sortMode == mode
                                )
                            )
                        }
                    }
                }

                // Category summary
                if (categories.size > 1) {
                    item(key = "categories") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.xl),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            items(categories) { cat ->
                                val count = templates.count { it.category == cat }
                                Surface(
                                    shape = RoundedCornerShape(radius.md),
                                    color = colors.accent.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.12f))
                                ) {
                                    Row(Modifier.padding(horizontal = spacing.md, vertical = spacing.sm), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                        Text(cat, fontSize = 12.sp, color = colors.accent, fontWeight = FontWeight.Medium)
                                        Text("$count", fontSize = 12.sp, color = colors.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                // Workflow cards
                items(filteredTemplates, key = { it.id }) { template ->
                    WorkflowCard(
                        template = template,
                        onClick = { viewingTemplate = template },
                        onLongPress = { longPressedTemplate = template },
                        modifier = Modifier.padding(horizontal = spacing.xl)
                    )
                }

                if (filteredTemplates.isEmpty() && searchQuery.isNotBlank()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(spacing.huge), contentAlignment = Alignment.Center) {
                            Text("No workflows match \"$searchQuery\"", color = colors.textMuted, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        WorkflowFormSheet(
            title = "Create Workflow",
            existingCategories = categories,
            onDismiss = { showAddSheet = false },
            onSave = { name, category, steps ->
                viewModel.saveTemplate(name, category, steps)
                showAddSheet = false
            }
        )
    }

    editingTemplate?.let { template ->
        WorkflowFormSheet(
            title = "Edit Workflow",
            initialName = template.name,
            initialCategory = template.category,
            initialSteps = template.steps.sortedBy { it.order }.map { it.title },
            existingCategories = categories,
            onDismiss = { editingTemplate = null },
            onSave = { name, category, steps ->
                viewModel.updateTemplate(template, name, category, steps)
                editingTemplate = null
            }
        )
    }

    templateToDelete?.let { template ->
        DeleteConfirmDialog(
            title = "Delete Workflow?",
            message = "This will permanently delete '${template.name}' and its ${template.steps.size} steps.",
            onConfirm = { viewModel.deleteTemplate(template); templateToDelete = null },
            onDismiss = { templateToDelete = null }
        )
    }

    longPressedTemplate?.let { template ->
        LongPressActionSheet(
            title = template.name,
            subtitle = "${template.category} • ${template.steps.size} steps",
            actions = listOf(
                LongPressAction("Edit", Icons.Default.Edit) { editingTemplate = template; longPressedTemplate = null },
                LongPressAction("Duplicate", Icons.Default.ContentCopy) {
                    viewModel.saveTemplate(template.name + " (Copy)", template.category, template.steps.sortedBy { it.order }.map { it.title })
                    longPressedTemplate = null
                },
                LongPressAction("Delete", Icons.Default.Delete, destructive = true) { templateToDelete = template; longPressedTemplate = null }
            ),
            onDismiss = { longPressedTemplate = null }
        )
    }

    viewingTemplate?.let { template ->
        WorkflowDetailSheet(template = template, onDismiss = { viewingTemplate = null })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkflowCard(template: WorkflowTemplate, onClick: () -> Unit, onLongPress: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val haptic = rememberHaptic()
    Surface(
        shape = RoundedCornerShape(radius.lg),
        color = colors.surfaceVariant.copy(alpha = 0.7f),
        modifier = modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = { haptic.heavy(); onLongPress() })
    ) {
        Column(Modifier.padding(spacing.lg)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(spacing.huge).clip(RoundedCornerShape(radius.md)).background(colors.primary.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AccountTree, null, tint = colors.primary, modifier = Modifier.size(spacing.xl))
                }
                Spacer(Modifier.width(spacing.md))
                Column(Modifier.weight(1f)) {
                    Text(template.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text(template.category, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                }
                Surface(color = colors.border, shape = RoundedCornerShape(radius.sm)) {
                    Text(
                        "${template.steps.size} steps",
                        modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
                        style = MaterialTheme.typography.labelSmall, color = colors.textSecondary
                    )
                }
            }

            if (template.steps.isNotEmpty()) {
                Spacer(Modifier.height(spacing.md))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    template.steps.sortedBy { it.order }.take(5).forEachIndexed { i, step ->
                        Surface(
                            shape = RoundedCornerShape(radius.sm),
                            color = colors.primary.copy(alpha = 0.06f + (i * 0.02f)),
                            border = BorderStroke(0.5.dp, colors.primary.copy(alpha = 0.1f))
                        ) {
                            Text(
                                step.title,
                                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                                fontSize = 11.sp, color = colors.textSecondary, maxLines = 1
                            )
                        }
                    }
                    if (template.steps.size > 5) {
                        Text("+${template.steps.size - 5}", fontSize = 11.sp, color = colors.textMuted, modifier = Modifier.align(Alignment.CenterVertically))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowFormSheet(
    title: String,
    initialName: String = "",
    initialCategory: String = "",
    initialSteps: List<String> = listOf("Survey", "Installation", "Testing"),
    existingCategories: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (String, String, List<String>) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var name by remember { mutableStateOf(initialName) }
    var category by remember { mutableStateOf(initialCategory) }
    val steps = remember { mutableStateListOf<String>().also { it.addAll(initialSteps) } }
    var showCategorySuggestions by remember { mutableStateOf(false) }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)

            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "Workflow Name",
                placeholder = "e.g. CCTV Setup",
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                AppTextField(
                    value = category,
                    onValueChange = { category = it; showCategorySuggestions = it.isNotBlank() },
                    label = "Category",
                    placeholder = "e.g. CCTV",
                    modifier = Modifier.fillMaxWidth()
                )
                // Category suggestions
                val suggestions = existingCategories.filter { it.contains(category, ignoreCase = true) && it != category }
                if (showCategorySuggestions && suggestions.isNotEmpty()) {
                    Surface(color = colors.surface, shape = RoundedCornerShape(radius.md)) {
                        Column(Modifier.padding(spacing.xs)) {
                            suggestions.take(4).forEach { suggestion ->
                                TextButton(onClick = { category = suggestion; showCategorySuggestions = false }, modifier = Modifier.fillMaxWidth()) {
                                    Text(suggestion, color = colors.textPrimary, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Steps (${steps.size})", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                TextButton(onClick = { steps.add("") }) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(spacing.lg))
                    Spacer(Modifier.width(spacing.xs))
                    Text("Add")
                }
            }

            steps.forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text("${index + 1}", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.width(spacing.xl))
                    AppTextField(
                        value = step,
                        onValueChange = { steps[index] = it },
                        label = "Step ${index + 1}",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { if (steps.size > 1) steps.removeAt(index) }, modifier = Modifier.size(spacing.xxxl)) {
                        Icon(Icons.Default.Close, null, tint = colors.error.copy(alpha = 0.7f), modifier = Modifier.size(spacing.lg))
                    }
                }
            }

            Spacer(Modifier.height(spacing.xs))
            AppButton(
                text = "Save Workflow",
                onClick = { if (name.isNotBlank() && category.isNotBlank()) onSave(name, category, steps.filter { it.isNotBlank() }) },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && category.isNotBlank() && steps.any { it.isNotBlank() }
            )
            Spacer(Modifier.height(spacing.lg))
        }
    }
}

@Composable
private fun EmptyWorkflowsState(onAdd: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.Route, null, modifier = Modifier.size(64.dp), tint = colors.border)
        Spacer(Modifier.height(spacing.lg))
        Text("No workflows yet", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
        Text("Create templates to track project milestones", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        Spacer(Modifier.height(spacing.xxl))
        AppButton(text = "Create Workflow", onClick = onAdd)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowDetailSheet(template: WorkflowTemplate, onDismiss: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(template.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = colors.textPrimary)
                    Text(template.category, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                }
                Surface(color = colors.primary.copy(alpha = 0.1f), shape = RoundedCornerShape(radius.sm)) {
                    Text("${template.steps.size} steps", modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm), style = MaterialTheme.typography.labelMedium, color = colors.primary, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = colors.divider)

            template.steps.sortedBy { it.order }.forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = spacing.xs)) {
                    Surface(color = colors.primary.copy(alpha = 0.1f), shape = CircleShape, modifier = Modifier.size(spacing.xxl)) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = colors.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.width(spacing.md))
                    Column {
                        Text(step.title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                        if (step.description.isNotBlank()) {
                            Text(step.description, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(spacing.sm))
        }
    }
}
