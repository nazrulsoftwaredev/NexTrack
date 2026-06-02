package com.nazrul.nextrack.features.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.tooling.preview.Preview
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme

@Composable
fun EditNetworkEntityScreen(
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: EditNetworkEntityViewModel = hiltViewModel()
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NexTheme.colors

    when (val state = uiState) {

        is EditNetworkUiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = colors.primary
                )
            }
        }

        is EditNetworkUiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.message,
                    color = colors.error
                )
            }
        }

        is EditNetworkUiState.Success -> {
            EditEntityContent(
                initialEntity = state.entity,
                onBack = onBack,
                onSave = { updated ->
                    viewModel.updateEntity(updated) {
                        onBack()
                    }
                },
                onDelete = {
                    viewModel.deleteEntity {
                        onDeleted()
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditEntityContent(
    initialEntity: NetworkEntity,
    onBack: () -> Unit,
    onSave: (NetworkEntity) -> Unit,
    onDelete: () -> Unit
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    // FORM STATES
    var name by rememberSaveable { mutableStateOf(initialEntity.name) }
    var phone by rememberSaveable { mutableStateOf(initialEntity.phone) }
    var whatsapp by rememberSaveable { mutableStateOf(initialEntity.whatsapp ?: "") }
    var email by rememberSaveable { mutableStateOf(initialEntity.email ?: "") }
    var relationshipType by rememberSaveable { mutableStateOf(initialEntity.relationshipType) }
    var companyName by rememberSaveable { mutableStateOf(initialEntity.companyName ?: "") }
    var jobTitle by rememberSaveable { mutableStateOf(initialEntity.jobTitle ?: "") }
    var address by rememberSaveable { mutableStateOf(initialEntity.address) }
    var notes by rememberSaveable { mutableStateOf(initialEntity.notes) }

    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }

    val canSave = remember(name, phone) {
        name.isNotBlank() && phone.isNotBlank()
    }

    val relationshipTypes = remember {
        listOf("Client", "Vendor", "Friend", "Corporate", "Family", "Event")
    }

    if (showDeleteConfirmation) {
        com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog(
            title = "Delete Contact?",
            message = "This action permanently removes this contact.",
            onConfirm = {
                showDeleteConfirmation = false
                onDelete()
            },
            onDismiss = {
                showDeleteConfirmation = false
            }
        )
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Edit Contact",
                subtitle = "Manage relationship details",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirmation = true }) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = colors.error)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = colors.surface,
                tonalElevation = 10.dp,
                shadowElevation = 12.dp,
                modifier = Modifier.imePadding()
            ) {
                AppButton(
                    text = "Save Changes",
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md)
                        .navigationBarsPadding()
                        .height(56.dp),
                    onClick = {
                        onSave(
                            initialEntity.copy(
                                name = name.trim(),
                                phone = phone.trim(),
                                whatsapp = whatsapp.ifBlank { null },
                                email = email.ifBlank { null },
                                relationshipType = relationshipType,
                                companyName = companyName.ifBlank { null },
                                jobTitle = jobTitle.ifBlank { null },
                                address = address.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Spacer(modifier = Modifier.height(spacing.sm))

            /**
             * HERO CARD
             */
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPadding),
                shape = RoundedCornerShape(radius.xl),
                color = colors.primary.copy(alpha = 0.08f)
            ) {
                Row(
                    modifier = Modifier.padding(spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.lg)
                ) {
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(colors.primary.copy(alpha = 0.2f), colors.accent.copy(alpha = 0.15f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = name.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (name.isBlank()) "Edit Contact" else name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Updating professional profile details.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                }
            }

            /**
             * CONTACT INFORMATION
             */
            ModernSection(title = "CONTACT INFORMATION") {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Full Name",
                    placeholder = "Enter name",
                    modifier = Modifier.fillMaxWidth()
                )
                AppTextField(
                    value = phone,
                    onValueChange = { phone = it; whatsapp = it },
                    label = "Phone Number",
                    placeholder = "01XXXXXXXXX",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                AppTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email Address",
                    placeholder = "email@example.com",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            /**
             * RELATIONSHIP
             */
            ModernSection(title = "RELATIONSHIP") {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    relationshipTypes.forEach { type ->
                        val selected = relationshipType == type
                        FilterChip(
                            selected = selected,
                            onClick = { relationshipType = type },
                            label = { Text(type) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.padding(bottom = spacing.xs)
                        )
                    }
                }
            }

            /**
             * PROFESSIONAL DETAILS
             */
            ModernSection(title = "PROFESSIONAL DETAILS") {
                AppTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = "Company Name",
                    placeholder = "Enter company",
                    modifier = Modifier.fillMaxWidth()
                )
                AppTextField(
                    value = jobTitle,
                    onValueChange = { jobTitle = it },
                    label = "Job Title / Role",
                    placeholder = "Enter role",
                    modifier = Modifier.fillMaxWidth()
                )
                AppTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = "Business Address",
                    placeholder = "City, Country",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            /**
             * ADDITIONAL NOTES
             */
            ModernSection(title = "ADDITIONAL NOTES") {
                AppTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes",
                    placeholder = "Write additional details...",
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )
            }
        }
    }
}

@Composable
private fun ModernSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    val radius = NexTheme.radius

    Column(
        modifier = Modifier.padding(horizontal = spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textMuted
        )

        Surface(
            shape = RoundedCornerShape(radius.xl),
            color = colors.surface,
        ) {
            Column(
                modifier = Modifier.padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                content = content
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditNetworkEntityScreenPreview() {
    NexTrackTheme {
        EditEntityContent(
            initialEntity = NetworkEntity(
                id = 1L,
                name = "Nazrul Islam",
                phone = "01700000000",
                relationshipType = "Client"
            ),
            onBack = {},
            onSave = {},
            onDelete = {}
        )
    }
}