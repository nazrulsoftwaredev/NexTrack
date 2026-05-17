package com.nazrul.nextrack.features.work.workflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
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
import com.nazrul.nextrack.core.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowSettingsScreen(
    onBack: () -> Unit,
    viewModel: WorkflowViewModel = hiltViewModel()
) {
    val templates by viewModel.templates.collectAsState()
    var showAddSheet by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var templateToDelete by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var longPressedTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }
    var viewingTemplate by remember { mutableStateOf<WorkflowTemplate?>(null) }

    Scaffold(
        containerColor = NexTheme.colors.background,
        topBar = {
            AppTopBar(
                title = "Workflows",
                subtitle = "Custom project steps",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = NexTheme.colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddSheet = true }) {
                        Icon(Icons.Rounded.Add, "Add Workflow", tint = NexTheme.colors.primary)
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(templates, key = { it.id }) { template ->
                    WorkflowCard(
                        template = template,
                        onClick = { viewingTemplate = template },
                        onLongPress = { longPressedTemplate = template }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        WorkflowFormSheet(
            title = "Create Workflow",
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
            message = "This will permanently delete '${template.name}'.",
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
private fun WorkflowCard(template: WorkflowTemplate, onClick: () -> Unit, onLongPress: () -> Unit) {
    val haptic = rememberHaptic()
    Surface(
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = Neutral850.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f)),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = { haptic.heavy(); onLongPress() })
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(template.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                    Text(template.category, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.primary)
                }
                Text("${template.steps.size} steps", style = MaterialTheme.typography.labelSmall, color = Neutral500)
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                template.steps.sortedBy { it.order }.forEach { step ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(NexTheme.colors.primary.copy(alpha = 0.4f)))
                        Spacer(Modifier.width(12.dp))
                        Text(step.title, style = MaterialTheme.typography.bodySmall, color = Neutral300)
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
    onDismiss: () -> Unit,
    onSave: (String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var category by remember { mutableStateOf(initialCategory) }
    val steps = remember { mutableStateListOf<String>().also { it.addAll(initialSteps) } }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Neutral100)

            AppTextField(value = name, onValueChange = { name = it }, label = "Workflow Name", placeholder = "e.g. CCTV Setup", modifier = Modifier.fillMaxWidth())
            AppTextField(value = category, onValueChange = { category = it }, label = "Category", placeholder = "e.g. CCTV", modifier = Modifier.fillMaxWidth())

            Text("Steps", style = MaterialTheme.typography.labelLarge, color = Neutral400)

            steps.forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = step, onValueChange = { steps[index] = it }, label = "Step ${index + 1}", modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (steps.size > 1) steps.removeAt(index) }) {
                        Icon(Icons.Default.Close, null, tint = Error400)
                    }
                }
            }

            TextButton(onClick = { steps.add("") }, modifier = Modifier.align(Alignment.Start)) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Add Step")
            }

            AppButton(
                text = "Save Workflow",
                onClick = { if (name.isNotBlank() && category.isNotBlank()) onSave(name, category, steps.filter { it.isNotBlank() }) },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && category.isNotBlank() && steps.any { it.isNotBlank() }
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EmptyWorkflowsState(onAdd: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.Route, null, modifier = Modifier.size(64.dp), tint = Neutral700)
        Spacer(Modifier.height(16.dp))
        Text("No workflows defined", style = MaterialTheme.typography.titleMedium, color = Neutral400)
        Text("Create templates to track project milestones", style = MaterialTheme.typography.bodySmall, color = Neutral500)
        Spacer(Modifier.height(24.dp))
        AppButton(text = "Create Workflow", onClick = onAdd)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowDetailSheet(template: WorkflowTemplate, onDismiss: () -> Unit) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(template.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Neutral100)
                    Text(template.category, style = MaterialTheme.typography.labelMedium, color = NexTheme.colors.primary)
                }
                Surface(color = NexTheme.colors.primary.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp)) {
                    Text("${template.steps.size} steps", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = NexTheme.colors.primary, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))

            template.steps.sortedBy { it.order }.forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 4.dp)) {
                    Surface(color = NexTheme.colors.primary.copy(alpha = 0.12f), shape = CircleShape, modifier = Modifier.size(28.dp)) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(step.title, style = MaterialTheme.typography.bodyLarge, color = Neutral100, fontWeight = FontWeight.Medium)
                        if (step.description.isNotBlank()) {
                            Text(step.description, style = MaterialTheme.typography.bodySmall, color = Neutral500)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
