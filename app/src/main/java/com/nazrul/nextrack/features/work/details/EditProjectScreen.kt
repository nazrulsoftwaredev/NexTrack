package com.nazrul.nextrack.features.work.details

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectScreen(
    onBack: () -> Unit,
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {
    val project by viewModel.project.collectAsState()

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

    Scaffold(
        containerColor = NexTheme.colors.background,
        topBar = {
            AppTopBar(
                title = "Edit Project",
                subtitle = project?.title ?: "",
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200) } }
            )
        },
        bottomBar = {
            Surface(color = NexTheme.colors.background.copy(alpha = 0.96f), tonalElevation = 8.dp) {
                Button(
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp).navigationBarsPadding().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = title.isNotBlank()
                ) {
                    Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EditField(value = title, onValueChange = { title = it }, placeholder = "Project title", icon = Icons.Default.Work)
            EditField(value = category, onValueChange = { category = it }, placeholder = "Category", icon = Icons.Default.LocalOffer)
            EditField(value = location, onValueChange = { location = it }, placeholder = "Location (optional)", icon = Icons.Default.LocationOn)
            EditField(value = budget, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) budget = it }, placeholder = "Budget", icon = Icons.Default.AttachMoney, keyboardType = KeyboardType.Number)

            // Priority
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Priority", style = MaterialTheme.typography.labelMedium, color = Neutral400)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Medium", "High", "Emergency").forEach { item ->
                        FilterChip(
                            selected = priority == item,
                            onClick = { priority = item },
                            label = { Text(item, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (item) { "Emergency" -> Error400; "High" -> Warning400; else -> NexTheme.colors.primary }.copy(alpha = 0.15f),
                                selectedLabelColor = when (item) { "Emergency" -> Error400; "High" -> Warning400; else -> NexTheme.colors.primary },
                                containerColor = Color.White.copy(alpha = 0.06f), labelColor = Neutral400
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
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = NexTheme.colors.surface.copy(alpha = 0.6f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Neutral500, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = value, onValueChange = onValueChange, singleLine = true,
                textStyle = TextStyle(color = Neutral100),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.weight(1f),
                decorationBox = { inner -> Box { if (value.isEmpty()) Text(placeholder, color = Neutral600); inner() } }
            )
        }
    }
}
