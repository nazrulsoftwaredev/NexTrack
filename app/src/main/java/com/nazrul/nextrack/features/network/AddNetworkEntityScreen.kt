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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.NexTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNetworkEntityScreen(
    onBack: () -> Unit,
    viewModel: NetworkViewModel = hiltViewModel()
) {
    // Identity
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    // Relationship
    var relationshipType by remember { mutableStateOf("Client") }
    var selectedTags by remember { mutableStateOf(setOf<String>()) }

    // Business Info
    var companyName by remember { mutableStateOf("") }
    var jobTitle by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    // Others
    var notes by remember { mutableStateOf("") }

    var showBusinessDetails by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = NexTheme.colors.background,
        topBar = {
            AppTopBar(
                title = "New Relationship",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NexTheme.colors.textPrimary)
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
                // Identity Section
                CrmSection(title = "Identity", icon = Icons.Rounded.Person) {
                    Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)) {
                        AppTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = "Full Name",
                            placeholder = "e.g. Nazrul Islam",
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)) {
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
                        }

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

                // Relationship Type Section
                CrmSection(title = "Relationship", icon = Icons.Rounded.Category) {
                    Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)) {
                        Text(
                            "Select Category",
                            style = MaterialTheme.typography.labelMedium,
                            color = NexTheme.colors.textSecondary
                        )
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
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = NexTheme.colors.border,
                                        selectedBorderColor = NexTheme.colors.primary.copy(alpha = 0.5f)
                                    )
                                )
                            }
                        }

                        Text(
                            "Quick Tags",
                            style = MaterialTheme.typography.labelMedium,
                            color = NexTheme.colors.textSecondary,
                            modifier = Modifier.padding(top = NexTheme.spacing.sm)
                        )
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
                                    ),
                                    border = AssistChipDefaults.assistChipBorder(
                                        enabled = true,
                                        borderColor = if (isSelected) NexTheme.colors.primary.copy(alpha = 0.3f) else NexTheme.colors.border.copy(alpha = 0.5f)
                                    )
                                )
                            }
                        }
                    }
                }

                // Business Info Section (Optional Toggle)
                Column {
                    Surface(
                        onClick = { showBusinessDetails = !showBusinessDetails },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(NexTheme.radius.md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = NexTheme.spacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)) {
                                Icon(Icons.Rounded.Business, null, tint = NexTheme.colors.primary, modifier = Modifier.size(20.dp))
                                Text("Business Details", style = MaterialTheme.typography.titleSmall, color = NexTheme.colors.textPrimary)
                            }
                            Icon(
                                if (showBusinessDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                null,
                                tint = NexTheme.colors.textMuted
                            )
                        }
                    }

                    AnimatedVisibility(visible = showBusinessDetails) {
                        Column(
                            modifier = Modifier.padding(top = NexTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)
                        ) {
                            AppTextField(
                                value = companyName,
                                onValueChange = { companyName = it },
                                label = "Company / Shop Name",
                                placeholder = "e.g. Star Event Lighting",
                                modifier = Modifier.fillMaxWidth()
                            )
                            AppTextField(
                                value = jobTitle,
                                onValueChange = { jobTitle = it },
                                label = "Job Title / Role",
                                placeholder = "e.g. Event Manager",
                                modifier = Modifier.fillMaxWidth()
                            )
                            AppTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = "Office Address",
                                placeholder = "e.g. Dhanmondi, Dhaka",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Notes Section
                CrmSection(title = "Notes & Memo", icon = Icons.AutoMirrored.Rounded.Notes) {
                    AppTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Additional Information",
                        placeholder = "Write anything important about this contact...",
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        singleLine = false
                    )
                }

                Spacer(Modifier.height(80.dp))
            }

            // Bottom Sticky Save Button
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, NexTheme.colors.background.copy(alpha = 0.95f))
                        )
                    )
                    .padding(NexTheme.spacing.screenPadding)
            ) {
                AppButton(
                    text = "Save Profile",
                    onClick = {
                        val entity = NetworkEntity(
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
                        )
                        viewModel.addEntity(entity)
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank() && phone.isNotBlank()
                )
            }
        }
    }
}

@Composable
fun CrmSection(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)) {
            Icon(icon, null, tint = NexTheme.colors.primary, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = NexTheme.colors.textPrimary, fontWeight = FontWeight.Bold)
        }
        Surface(
            color = NexTheme.colors.surface.copy(alpha = 0.4f),
            shape = RoundedCornerShape(NexTheme.radius.lg),
            border = BorderStroke(1.dp, NexTheme.colors.border.copy(alpha = 0.2f))
        ) {
            Box(modifier = Modifier.padding(NexTheme.spacing.screenPadding)) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = { content() }
    )
}
