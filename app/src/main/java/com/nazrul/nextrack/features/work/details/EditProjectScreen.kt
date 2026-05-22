package com.nazrul.nextrack.features.work.details

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectScreen(
    onBack: () -> Unit,
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val project by viewModel.project.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("Medium") }
    var notes by remember { mutableStateOf("") }
    var initialized by remember { mutableStateOf(false) }

    // Initialize fields from project
    LaunchedEffect(project) {
        project?.let { p ->
            if (!initialized) {
                title = p.title
                category = p.category
                location = p.location
                budget = if (p.income > 0) p.income.toString() else ""
                priority = p.priority
                notes = p.notes
                initialized = true
            }
        }
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Edit Project",
                subtitle = project?.title ?: "",
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary) } }
            )
        },
        bottomBar = {
            Surface(color = colors.background.copy(alpha = 0.96f), tonalElevation = spacing.sm) {
                AppButton(
                    onClick = {
                        project?.let { p ->
                            viewModel.updateProject(
                                p.copy(
                                    title = title,
                                    category = category.ifBlank { p.category },
                                    location = location,
                                    income = budget.toDoubleOrNull() ?: p.income,
                                    priority = priority,
                                    notes = notes
                                )
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.xl, vertical = spacing.lg).navigationBarsPadding().height(52.dp),
                    enabled = title.isNotBlank()
                ) {
                    Icon(Icons.Default.Save, null); Spacer(Modifier.width(spacing.sm)); Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            EditField(value = title, onValueChange = { title = it }, placeholder = "Project title", icon = Icons.Default.Work)
            EditField(value = category, onValueChange = { category = it }, placeholder = "Category", icon = Icons.Default.LocalOffer)
            EditField(value = location, onValueChange = { location = it }, placeholder = "Location (optional)", icon = Icons.Default.LocationOn)
            EditField(value = budget, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) budget = it }, placeholder = "Budget", icon = Icons.Default.AttachMoney, keyboardType = KeyboardType.Number)

            // Priority
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text("Priority", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    listOf("Low", "Medium", "High", "Emergency").forEach { item ->
                        FilterChip(
                            selected = priority == item,
                            onClick = { priority = item },
                            label = { Text(item, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (item) { "Emergency" -> colors.error; "High" -> colors.warning; else -> colors.primary }.copy(alpha = 0.15f),
                                selectedLabelColor = when (item) { "Emergency" -> colors.error; "High" -> colors.warning; else -> colors.primary },
                                containerColor = colors.surface, labelColor = colors.textSecondary
                            )
                        )
                    }
                }
            }

            EditField(value = notes, onValueChange = { notes = it }, placeholder = "Notes (optional)", icon = Icons.Default.Notes)
            Spacer(Modifier.height(60.dp))
        }
    }
}

@Composable
private fun EditField(value: String, onValueChange: (String) -> Unit, placeholder: String, icon: ImageVector, keyboardType: KeyboardType = KeyboardType.Text) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(radius.lg), color = colors.surface.copy(alpha = 0.6f)) {
        Row(Modifier.padding(spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = colors.textMuted, modifier = Modifier.size(spacing.xl))
            Spacer(Modifier.width(spacing.md))
            BasicTextField(
                value = value, onValueChange = onValueChange, singleLine = true,
                textStyle = TextStyle(color = colors.textPrimary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.weight(1f),
                decorationBox = { inner -> Box { if (value.isEmpty()) Text(placeholder, color = colors.textMuted); inner() } }
            )
        }
    }
}
