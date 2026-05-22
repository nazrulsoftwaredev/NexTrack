package com.nazrul.nextrack.features.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme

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

    var relationshipType by rememberSaveable {
        mutableStateOf(initialEntity.relationshipType)
    }

    var selectedTags by rememberSaveable {
        mutableStateOf(initialEntity.tags.toSet())
    }

    var companyName by rememberSaveable {
        mutableStateOf(initialEntity.companyName ?: "")
    }

    var jobTitle by rememberSaveable {
        mutableStateOf(initialEntity.jobTitle ?: "")
    }

    var address by rememberSaveable {
        mutableStateOf(initialEntity.address)
    }

    var notes by rememberSaveable {
        mutableStateOf(initialEntity.notes)
    }

    var showBusinessDetails by rememberSaveable {
        mutableStateOf(
            initialEntity.companyName?.isNotBlank() == true ||
                    initialEntity.jobTitle?.isNotBlank() == true ||
                    initialEntity.address.isNotBlank()
        )
    }

    var showDeleteConfirmation by rememberSaveable {
        mutableStateOf(false)
    }

    val canSave = remember(name, phone) {
        name.isNotBlank() && phone.isNotBlank()
    }

    val relationshipTypes = remember {
        listOf(
            "Client",
            "Vendor",
            "Friend",
            "Corporate",
            "Family",
            "Event"
        )
    }

    val tags = remember {
        listOf(
            "VIP",
            "Frequent",
            "Trusted",
            "Corporate",
            "Priority"
        )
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
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = colors.textPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            showDeleteConfirmation = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.error
                        )
                    }
                }
            )
        }
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.lg)
                    .padding(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.xl)
            ) {

                Spacer(modifier = Modifier.height(4.dp))

                // PROFILE HEADER
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(
                                colors.primary.copy(alpha = 0.10f)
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

                    Spacer(modifier = Modifier.height(spacing.md))

                    Text(
                        text = if (name.isBlank()) "Edit Contact" else name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "Update relationship information",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )
                }

                // BASIC INFO
                MinimalEditSection(
                    title = "Basic Information",
                    icon = Icons.Rounded.Badge
                ) {

                    AppTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Full Name",
                        placeholder = "Nazrul Islam",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(spacing.lg))

                    AppTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            whatsapp = it
                        },
                        label = "Phone Number",
                        placeholder = "01XXXXXXXXX",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(spacing.lg))

                    AppTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Email Address",
                        placeholder = "example@gmail.com",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // RELATIONSHIP
                MinimalEditSection(
                    title = "Relationship",
                    icon = Icons.Rounded.Groups
                ) {

                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(spacing.md))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        items(relationshipTypes) { type ->

                            val selected = relationshipType == type

                            FilterChip(
                                selected = selected,
                                onClick = {
                                    relationshipType = type
                                },
                                label = {
                                    Text(type)
                                },
                                shape = RoundedCornerShape(100.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primary,
                                    selectedLabelColor = Color.White,
                                    containerColor = colors.surface,
                                    labelColor = colors.textSecondary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.xl))

                    Text(
                        text = "Tags",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(spacing.md))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        tags.forEach { tag ->

                            val selected = selectedTags.contains(tag)

                            SuggestionChip(
                                onClick = {
                                    selectedTags =
                                        if (selected) {
                                            selectedTags - tag
                                        } else {
                                            selectedTags + tag
                                        }
                                },
                                label = {
                                    Text(tag)
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (selected) {
                                        colors.primary.copy(alpha = 0.12f)
                                    } else {
                                        colors.surface
                                    },
                                    labelColor = if (selected) {
                                        colors.primary
                                    } else {
                                        colors.textMuted
                                    }
                                ),
                                border = null
                            )
                        }
                    }
                }

                // BUSINESS
                MinimalEditSection(
                    title = "Business Details",
                    icon = Icons.Rounded.Business,
                    action = {
                        IconButton(
                            onClick = {
                                showBusinessDetails = !showBusinessDetails
                            }
                        ) {
                            Icon(
                                imageVector = if (showBusinessDetails) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = null,
                                tint = colors.textMuted
                            )
                        }
                    }
                ) {

                    AnimatedVisibility(
                        visible = showBusinessDetails,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {

                        Column {

                            AppTextField(
                                value = companyName,
                                onValueChange = {
                                    companyName = it
                                },
                                label = "Company",
                                placeholder = "NexTrack Ltd",
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(spacing.lg))

                            AppTextField(
                                value = jobTitle,
                                onValueChange = {
                                    jobTitle = it
                                },
                                label = "Role",
                                placeholder = "Manager",
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(spacing.lg))

                            AppTextField(
                                value = address,
                                onValueChange = {
                                    address = it
                                },
                                label = "Address",
                                placeholder = "Dhaka, Bangladesh",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // NOTES
                MinimalEditSection(
                    title = "Notes",
                    icon = Icons.AutoMirrored.Rounded.Notes
                ) {

                    AppTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Additional Notes",
                        placeholder = "Write important details...",
                        singleLine = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // BOTTOM ACTION
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                color = colors.background.copy(alpha = 0.96f)
            ) {

                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = spacing.lg)
                        .padding(top = spacing.md, bottom = spacing.lg)
                ) {

                    AppButton(
                        text = "Save Changes",
                        enabled = canSave,
                        modifier = Modifier
                            .fillMaxWidth()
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
                                    notes = notes.trim(),
                                    tags = selectedTags.toList()
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalEditSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surface,
        shape = RoundedCornerShape(radius.xl),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {

        Column(
            modifier = Modifier.padding(spacing.lg)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            colors.primary.copy(alpha = 0.10f)
                        ),
                    contentAlignment = Alignment.Center
                ) {

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.weight(1f))

                action?.invoke()
            }

            Spacer(modifier = Modifier.height(spacing.xl))

            content()
        }
    }
}