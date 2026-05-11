package com.nazrul.nextrack.features.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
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
                CircularProgressIndicator(color = Primary500)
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
                Text(state.message, color = Error500)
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
            title = { Text("Delete Contact?", color = Neutral100) },
            text = { Text("This will permanently remove this contact and all associated data.", color = Neutral400) },
            confirmButton = {
                TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = Error400)) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel", color = Neutral400)
                }
            },
            containerColor = Neutral900,
            shape = RoundedCornerShape(28.dp)
        )
    }

    Scaffold(
        containerColor = Neutral950,
        topBar = {
            AppTopBar(
                title = "Edit Relationship",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Neutral100)
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirmation = true }) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete Contact", tint = Error400)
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
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                CrmSection(title = "Identity", icon = Icons.Rounded.Person) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        val types = listOf("Client", "Vendor", "Event", "CCTV", "Friend", "Family")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(types) { type ->
                                val isSelected = relationshipType == type
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { relationshipType = type },
                                    label = { Text(type) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Primary500.copy(alpha = 0.2f),
                                        selectedLabelColor = Primary400,
                                        containerColor = Neutral850,
                                        labelColor = Neutral400
                                    )
                                )
                            }
                        }
                        val tags = listOf("VIP", "Frequent", "Late Payer", "High Trust", "Corporate")
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tags.forEach { tag ->
                                val isSelected = selectedTags.contains(tag)
                                AssistChip(
                                    onClick = {
                                        selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                                    },
                                    label = { Text(tag) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (isSelected) Primary500.copy(alpha = 0.1f) else Color.Transparent,
                                        labelColor = if (isSelected) Primary400 else Neutral500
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
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Rounded.Business, null, tint = Primary400, modifier = Modifier.size(20.dp))
                                Text("Business Details", style = MaterialTheme.typography.titleSmall, color = Neutral100)
                            }
                            Icon(if (showBusinessDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Neutral500)
                        }
                    }
                    AnimatedVisibility(visible = showBusinessDetails) {
                        Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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

            Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(brush = Brush.verticalGradient(listOf(Color.Transparent, Neutral950.copy(alpha = 0.95f)))).padding(24.dp)) {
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
