package com.nazrul.nextrack.features.work.workflow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.WorkflowTemplate
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.*

private const val MAX_PREVIEW_STEPS = 5

enum class WorkflowSortMode(val label: String) {
    RECENT("Recent"), NAME("Name"), STEPS("Steps"), CATEGORY("Category")
}

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class
)
@Composable
fun WorkflowSettingsScreen(
    onBack: () -> Unit, viewModel: WorkflowViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val templates by viewModel.templates.collectAsStateWithLifecycle()

    var showCreateSheet by rememberSaveable { mutableStateOf(false) }
    var selectedTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var editingTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var deleteTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var longPressTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf(WorkflowSortMode.RECENT) }
    var showSortSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val categories by remember(templates) {
        derivedStateOf {
            templates.map { it.category.trim() }.distinct().sorted()
        }
    }

    val filteredTemplates by remember(
        templates, searchQuery, sortMode
    ) {
        derivedStateOf {
            templates.filter { template ->
                    searchQuery.isBlank() || template.name.contains(
                        searchQuery,
                        true
                    ) || template.category.contains(searchQuery, true)
                }.let { list ->
                    when (sortMode) {
                        WorkflowSortMode.RECENT -> list
                        WorkflowSortMode.NAME -> list.sortedBy { it.name.lowercase() }

                        WorkflowSortMode.STEPS -> list.sortedByDescending { it.steps.size }

                        WorkflowSortMode.CATEGORY -> list.sortedBy { it.category.lowercase() }
                    }
                }
        }
    }

    NexTrackScaffold(topBar = {
        AppTopBar(title = "Workflows", subtitle = "${templates.size} templates", navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary
                )
            }
        }, actions = {
            IconButton(
                onClick = { showCreateSheet = true }) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Workflow",
                    tint = colors.primary
                )
            }
        })
    }, floatingActionButton = {
        AppFAB(
            onClick = { showCreateSheet = true },
            icon = Icons.Default.Add,
            label = "Add Workflow"
        )
    }) { paddingValues ->

        if (templates.isEmpty()) {
            EmptyWorkflowsState(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                onAdd = { showCreateSheet = true })

            return@NexTrackScaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(colors.background)
        ) {
            // Search and Filter inline
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl, vertical = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                AppSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search workflows...",
                    modifier = Modifier.weight(1f)
                )
                AppFilterButton(
                    onClick = { showSortSheet = true },
                    isActive = sortMode != WorkflowSortMode.RECENT
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = spacing.xl, end = spacing.xl, top = spacing.xs, bottom = 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {

                if (categories.size > 1) {
                    item(key = "categories") {
                        WorkflowCategorySection(
                            categories = categories, templates = templates
                        )
                    }
                }

                items(
                    items = filteredTemplates, key = { it.id }) { template ->

                    WorkflowCard(template = template, onClick = {
                        selectedTemplate = template
                    }, onLongPress = {
                        longPressTemplate = template
                    })
                }

                item(key = "empty-search") {
                    AnimatedVisibility(
                        visible = filteredTemplates.isEmpty(), enter = fadeIn(), exit = fadeOut()
                    ) {
                        EmptySearchResult(searchQuery)
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        WorkflowFormSheet(title = "Create Workflow", existingCategories = categories, onDismiss = {
            showCreateSheet = false
        }, onSave = { name, category, steps ->
            viewModel.saveTemplate(
                name = name, category = category, steps = steps
            )
            showCreateSheet = false
        })
    }

    editingTemplate?.let { template ->

        WorkflowFormSheet(
            title = "Edit Workflow",
            initialName = template.name,
            initialCategory = template.category,
            initialSteps = template.steps.sortedBy { it.order }.map { it.title },
            existingCategories = categories,
            onDismiss = {
                editingTemplate = null
            },
            onSave = { name, category, steps ->
                viewModel.updateTemplate(
                    template = template, name = name, category = category, steps = steps
                )
                editingTemplate = null
            })
    }

    deleteTemplate?.let { template ->

        DeleteConfirmDialog(
            title = "Delete Workflow?",
            message = "This will permanently delete '${template.name}' and ${template.steps.size} steps.",
            onConfirm = {
                viewModel.deleteTemplate(template)
                deleteTemplate = null
            },
            onDismiss = {
                deleteTemplate = null
            })
    }

    longPressTemplate?.let { template ->

        LongPressActionSheet(
            title = template.name,
            subtitle = "${template.category} • ${template.steps.size} steps",
            actions = listOf(
                LongPressAction(
                    label = "Edit", icon = Icons.Default.Edit
                ) {
                    editingTemplate = template
                    longPressTemplate = null
                }, LongPressAction(
                    label = "Duplicate", icon = Icons.Default.ContentCopy
                ) {
                    viewModel.saveTemplate(
                        name = "${template.name} (Copy)",
                        category = template.category,
                        steps = template.steps.sortedBy { it.order }.map { it.title })
                    longPressTemplate = null
                }, LongPressAction(
                    label = "Delete", icon = Icons.Default.Delete, destructive = true
                ) {
                    deleteTemplate = template
                    longPressTemplate = null
                }),
            onDismiss = {
                longPressTemplate = null
            })
    }

    selectedTemplate?.let { template ->
        WorkflowDetailSheet(
            template = template, onDismiss = {
                selectedTemplate = null
            })
    }

    if (showSortSheet) {
        SortBottomSheet(
            currentSort = sortMode,
            onSortSelected = { sortMode = it },
            onDismiss = { showSortSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortBottomSheet(
    currentSort: WorkflowSortMode,
    onSortSelected: (WorkflowSortMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.xxl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(
                "Sort Workflows",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(spacing.xs))
            WorkflowSortMode.entries.forEach { mode ->
                val selected = currentSort == mode
                Surface(
                    onClick = {
                        onSortSelected(mode)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(radius.md),
                    color = if (selected) colors.primary.copy(alpha = 0.08f) else Color.Transparent,
                    border = BorderStroke(1.dp, if (selected) colors.primary.copy(alpha = 0.2f) else Color.Transparent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.primary else colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkflowCategorySection(
    categories: List<String>, templates: List<WorkflowTemplate>
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {

        items(
            items = categories, key = { it }) { category ->

            val count = remember(category, templates) {
                templates.count { it.category == category }
            }

            Surface(
                shape = RoundedCornerShape(radius.md),
                color = colors.accent.copy(alpha = 0.08f),
                border = BorderStroke(
                    1.dp, colors.accent.copy(alpha = 0.14f)
                )
            ) {

                Row(
                    modifier = Modifier.padding(
                        horizontal = spacing.md, vertical = spacing.sm
                    ),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = category,
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = count.toString(), color = colors.textMuted, fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkflowCard(
    template: WorkflowTemplate,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val haptic = rememberHaptic()

    val orderedSteps by remember(template.steps) {
        derivedStateOf {
            template.steps.sortedBy { it.order }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth().combinedClickable(
            onClick = onClick, onLongClick = {
                haptic.heavy()
                onLongPress()
            }),
        shape = RoundedCornerShape(radius.lg),
        color = colors.card,
        tonalElevation = 0.dp,
        border = BorderStroke(
            1.dp, colors.border
        )) {

        Column(
            modifier = Modifier.padding(spacing.lg)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                        .background(colors.primary.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountTree,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(spacing.md))

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = template.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                }

                WorkflowStepsBadge(
                    count = template.steps.size
                )
            }

            if (orderedSteps.isNotEmpty()) {

                Spacer(modifier = Modifier.height(spacing.md))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {

                    items(
                        items = orderedSteps.take(MAX_PREVIEW_STEPS), key = { it.id }) { step ->

                        Surface(
                            shape = RoundedCornerShape(radius.sm),
                            color = colors.primary.copy(alpha = 0.06f),
                            border = BorderStroke(
                                0.5.dp, colors.primary.copy(alpha = 0.12f)
                            )
                        ) {

                            Text(
                                text = step.title,
                                modifier = Modifier.padding(
                                    horizontal = spacing.sm, vertical = spacing.xs
                                ),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = colors.textSecondary
                            )
                        }
                    }

                    if (orderedSteps.size > MAX_PREVIEW_STEPS) {

                        item {
                            Text(
                                text = "+${orderedSteps.size - MAX_PREVIEW_STEPS}",
                                color = colors.textMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkflowStepsBadge(
    count: Int
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        shape = RoundedCornerShape(radius.sm),
        color = colors.primary.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.15f))
    ) {
        Text(
            text = "$count steps",
            modifier = Modifier.padding(
                horizontal = spacing.md, vertical = spacing.xs
            ),
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowFormSheet(
    title: String,
    initialName: String = "",
    initialCategory: String = "",
    initialSteps: List<String> = listOf(
        "Survey", "Installation", "Testing"
    ),
    existingCategories: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (String, String, List<String>) -> Unit
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var name by rememberSaveable { mutableStateOf(initialName) }
    var category by rememberSaveable { mutableStateOf(initialCategory) }

    val steps = remember {
        mutableStateListOf<String>().apply {
            addAll(initialSteps)
        }
    }

    val filteredSuggestions by remember(
        category, existingCategories
    ) {
        derivedStateOf {
            if (category.isBlank()) {
                emptyList()
            } else {
                existingCategories.filter {
                        it.contains(category, true) && it != category
                    }.take(4)
            }
        }
    }

    val canSave by remember(
        name, category, steps
    ) {
        derivedStateOf {
            name.isNotBlank() && category.isNotBlank() && steps.any { it.isNotBlank() }
        }
    }

    AppBottomSheet(
        onDismissRequest = onDismiss
    ) {

        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding()
                .imePadding().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {

            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = colors.textPrimary
            )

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
                    onValueChange = { category = it },
                    label = "Category",
                    placeholder = "e.g. Security",
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(
                    visible = filteredSuggestions.isNotEmpty()
                ) {

                    Surface(
                        modifier = Modifier.padding(top = spacing.sm),
                        shape = RoundedCornerShape(radius.md),
                        color = colors.surface
                    ) {

                        Column(
                            modifier = Modifier.padding(spacing.xs)
                        ) {

                            filteredSuggestions.forEach { suggestion ->

                                TextButton(
                                    onClick = {
                                        category = suggestion
                                    }, modifier = Modifier.fillMaxWidth()
                                ) {

                                    Text(
                                        text = suggestion,
                                        color = colors.textPrimary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            WorkflowStepsEditor(
                steps = steps
            )

            AppButton(
                text = "Save Workflow", onClick = {
                    onSave(
                        name.trim(),
                        category.trim(),
                        steps.map { it.trim() }.filter { it.isNotBlank() })
                }, enabled = canSave, modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(spacing.md))
        }
    }
}

@Composable
private fun WorkflowStepsEditor(
    steps: SnapshotStateList<String>
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "Steps (${steps.size})",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )

            TextButton(
                onClick = {
                    steps.add("")
                }) {

                Icon(
                    imageVector = Icons.Rounded.Add, contentDescription = null
                )

                Spacer(modifier = Modifier.width(spacing.xs))

                Text("Add")
            }
        }

        steps.forEachIndexed { index, step ->

            WorkflowStepInput(index = index, value = step, onValueChange = {
                steps[index] = it
            }, onRemove = {
                if (steps.size > 1) {
                    steps.removeAt(index)
                }
            })
        }
    }
}

@Composable
private fun WorkflowStepInput(
    index: Int, value: String, onValueChange: (String) -> Unit, onRemove: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {

        Text(
            text = "${index + 1}",
            color = colors.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(24.dp)
        )

        AppTextField(
            value = value,
            onValueChange = onValueChange,
            label = "Step ${index + 1}",
            modifier = Modifier.weight(1f)
        )

        IconButton(
            onClick = onRemove
        ) {

            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove Step",
                tint = colors.error
            )
        }
    }
}

@Composable
private fun EmptyWorkflowsState(
    modifier: Modifier = Modifier, onAdd: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Box(
        modifier = modifier, contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Icon(
                imageVector = Icons.Default.Route,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = colors.border
            )

            Spacer(modifier = Modifier.height(spacing.lg))

            Text(
                text = "No workflows yet",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(spacing.xs))

            Text(
                text = "Create reusable workflow templates for projects",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )

            Spacer(modifier = Modifier.height(spacing.xxl))

            AppButton(
                text = "Create Workflow", onClick = onAdd
            )
        }
    }
}

@Composable
private fun EmptySearchResult(
    query: String
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = spacing.huge),
        contentAlignment = Alignment.Center
    ) {

        Text(
            text = "No workflows found for \"$query\"", color = colors.textMuted, fontSize = 14.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowDetailSheet(
    template: WorkflowTemplate, onDismiss: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val orderedSteps by remember(template.steps) {
        derivedStateOf {
            template.steps.sortedBy { it.order }
        }
    }

    AppBottomSheet(
        onDismissRequest = onDismiss
    ) {

        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = template.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                }

                WorkflowStepsBadge(
                    count = template.steps.size
                )
            }

            HorizontalDivider(
                color = colors.divider
            )

            orderedSteps.forEachIndexed { index, step ->

                Row(
                    modifier = Modifier.padding(
                        vertical = spacing.xs
                    ), verticalAlignment = Alignment.Top
                ) {

                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = colors.primary.copy(alpha = 0.10f)
                    ) {

                        Box(
                            contentAlignment = Alignment.Center
                        ) {

                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(spacing.md))

                    Column {

                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium
                        )

                        if (step.description.isNotBlank()) {

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = step.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}