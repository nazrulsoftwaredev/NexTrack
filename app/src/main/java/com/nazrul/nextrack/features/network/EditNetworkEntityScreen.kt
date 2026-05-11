package com.nazrul.nextrack.features.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun EditNetworkEntityScreen(
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: EditNetworkEntityViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    when (val state = uiState) {
        is EditNetworkUiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NexTheme.colors.primary)
            }
        }
        is EditNetworkUiState.Success -> {
            EditEntityContent(
                initialEntity = state.entity,
                onBack = onBack,
                onSave = { updatedEntity ->
                    viewModel.updateEntity(updatedEntity) { onBack() }
                },
                onDelete = {
                    viewModel.deleteEntity { onDeleted() }
                }
            )
        }
        is EditNetworkUiState.Error -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(state.message, color = NexTheme.colors.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditEntityContent(
    initialEntity: NetworkEntity,
    onBack: () -> Unit,
    onSave: (NetworkEntity) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(initialEntity.name) }
    var phone by remember { mutableStateOf(initialEntity.phone) }
    var whatsapp by remember { mutableStateOf(initialEntity.whatsapp ?: "") }
    var email by remember { mutableStateOf(initialEntity.email ?: "") }
    var relationshipType by remember { mutableStateOf(initialEntity.relationshipType) }
    var selectedTags by remember { mutableStateOf(initialEntity.tags.toSet()) }
    var companyName by remember { mutableStateOf(initialEntity.companyName ?: "") }
    var jobTitle by remember { mutableStateOf(initialEntity.jobTitle ?: "") }
    var address by remember { mutableStateOf(initialEntity.address) }
    var notes by remember { mutableStateOf(initialEntity.notes) }
    var showBusinessDetails by remember { mutableStateOf(initialEntity.companyName?.isNotBlank() == true || initialEntity.jobTitle?.isNotBlank() == true || initialEntity.address.isNotBlank()) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Contact?", color = NexTheme.colors.textPrimary) },
            text = { Text("This will permanently remove this contact and all associated data.", color = NexTheme.colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { 
                    showDeleteConfirmation = false
                    onDelete() 
                }, colors = ButtonDefaults.textButtonColors(contentColor = NexTheme.colors.error)) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel", color = NexTheme.colors.textSecondary)
                }
            },
            containerColor = NexTheme.colors.background,
            shape = RoundedCornerShape(NexTheme.radius.xl)
        )
    }

    Scaffold(
        containerColor = NexTheme.colors.background,
        topBar = {
            AppTopBar(
                title = "Edit Contact",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NexTheme.colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirmation = true }) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete Contact", tint = NexTheme.colors.error)
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NexTheme.spacing.screenPadding, vertical = NexTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.xxl)
            ) {
                CrmSection(title = "Identity", icon = Icons.Rounded.Person) {
                    Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)) {
                        AppTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = "Full Name",
                            placeholder = "e.g. Nazrul Islam",
                            modifier = Modifier.fillMaxWidth()
                        )
                        AppTextField(
                            value = phone,
                            onValueChange = { 
                                phone = it 
                                whatsapp = it
                            },
                            label = "Phone & WhatsApp",
                            placeholder = "01xxxxxxxxx",
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                        )
                        AppTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = "Email Address",
                            placeholder = "example@mail.com",
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )
                    }
                }

                CrmSection(title = "Relationship", icon = Icons.Rounded.Category) {
                    Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)) {
                        val types = listOf("Client", "Vendor", "Event", "CCTV", "Friend", "Family")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)) {
                            items(types) { type ->
                                val isSelected = relationshipType == type
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { relationshipType = type },
                                    label = { Text(type) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NexTheme.colors.primary.copy(alpha = 0.2f),
                                        selectedLabelColor = NexTheme.colors.primary,
                                        containerColor = NexTheme.colors.surface,
                                        labelColor = NexTheme.colors.textSecondary
                                    )
                                )
                            }
                        }
                        val tags = listOf("VIP", "Frequent", "Late Payer", "High Trust", "Corporate")
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)
                        ) {
                            tags.forEach { tag ->
                                val isSelected = selectedTags.contains(tag)
                                AssistChip(
                                    onClick = {
                                        selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                                    },
                                    label = { Text(tag) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (isSelected) NexTheme.colors.primary.copy(alpha = 0.1f) else Color.Transparent,
                                        labelColor = if (isSelected) NexTheme.colors.primary else NexTheme.colors.textMuted
                                    )
                                )
                            }
                        }
                    }
                }

                Column {
                    Surface(
                        onClick = { showBusinessDetails = !showBusinessDetails },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(NexTheme.radius.md)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = NexTheme.spacing.sm), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)) {
                                Icon(Icons.Rounded.Business, null, tint = NexTheme.colors.primary, modifier = Modifier.size(20.dp))
                                Text("Business Details", style = MaterialTheme.typography.titleSmall, color = NexTheme.colors.textPrimary)
                            }
                            Icon(if (showBusinessDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = NexTheme.colors.textMuted)
                        }
                    }
                    AnimatedVisibility(visible = showBusinessDetails) {
                        Column(modifier = Modifier.padding(top = NexTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)) {
                            AppTextField(value = companyName, onValueChange = { companyName = it }, label = "Company Name", modifier = Modifier.fillMaxWidth())
                            AppTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = "Job Title", modifier = Modifier.fillMaxWidth())
                            AppTextField(value = address, onValueChange = { address = it }, label = "Office Address", modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                CrmSection(title = "Notes & Memo", icon = Icons.AutoMirrored.Rounded.Notes) {
                    AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes", modifier = Modifier.fillMaxWidth().height(120.dp), singleLine = false)
                }
                Spacer(Modifier.height(80.dp))
            }

            Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(brush = Brush.verticalGradient(listOf(Color.Transparent, NexTheme.colors.background.copy(alpha = 0.95f)))).padding(NexTheme.spacing.screenPadding)) {
                AppButton(
                    text = "Save Changes",
                    onClick = {
                        onSave(initialEntity.copy(
                            name = name,
                            phone = phone,
                            whatsapp = whatsapp.ifBlank { null },
                            email = email.ifBlank { null },
                            relationshipType = relationshipType,
                            companyName = companyName.ifBlank { null },
                            jobTitle = jobTitle.ifBlank { null },
                            address = address,
                            notes = notes,
                            tags = selectedTags.toList()
                        ))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank() && phone.isNotBlank()
                )
            }
        }
    }
}

