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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.tooling.preview.Preview
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNetworkEntityScreen(
    onBack: () -> Unit,
    viewModel: NetworkViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasContactPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasContactPermission = isGranted
        if (!isGranted) {
            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Contacts permission is required for suggestions")
        }
    }

    LaunchedEffect(Unit) {
        if (!hasContactPermission) {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val suggestions by viewModel.contactSuggestions.collectAsState()
    var isNameFocused by remember { mutableStateOf(false) }

    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var relationshipType by rememberSaveable { mutableStateOf("Client") }
    var companyName by rememberSaveable { mutableStateOf("") }
    var jobTitle by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var attempted by rememberSaveable { mutableStateOf(false) }

    // Validation computed from current state
    val nameValid = name.isNotBlank()
    val phoneValid = phone.length >= 10
    val emailValid = email.isBlank() || android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    val formValid = nameValid && phoneValid && emailValid

    val relationshipTypes = remember {
        listOf("Client", "Vendor", "Friend", "Corporate", "Family", "Event")
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "New Contact",
                subtitle = "Build your professional network",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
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
                    text = "Save Contact",
                    enabled = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md)
                        .navigationBarsPadding()
                        .height(56.dp),
                    onClick = {
                        attempted = true
                        val nameTrimmed = name.trim()
                        val phoneTrimmed = phone.trim()
                        val emailTrimmed = email.trim()

                        if (nameTrimmed.isBlank()) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Name is required")
                        } else if (phoneTrimmed.isBlank()) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Phone number is required")
                        } else if (phoneTrimmed.length < 10) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Phone number must be at least 10 digits")
                        } else if (emailTrimmed.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(emailTrimmed).matches()) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Invalid email format")
                        } else {
                            viewModel.addEntity(
                                NetworkEntity(
                                    name = nameTrimmed,
                                    phone = phoneTrimmed,
                                    whatsapp = phoneTrimmed,
                                    email = emailTrimmed.ifBlank { null },
                                    relationshipType = relationshipType,
                                    companyName = companyName.trim().ifBlank { null },
                                    jobTitle = jobTitle.trim().ifBlank { null },
                                    address = address.trim(),
                                    notes = notes.trim()
                                )
                            )
                            onBack()
                        }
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
            Spacer(Modifier.height(spacing.sm))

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
                    // Avatar preview
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (name.isNotBlank()) {
                            Text(
                                name.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.primary,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Person,
                                null,
                                Modifier.size(32.dp),
                                tint = colors.primary.copy(alpha = 0.5f)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Expand Network",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Add professionals to track deals and interactions.",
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
                    onValueChange = {
                        name = it
                        if (hasContactPermission) {
                            viewModel.searchDeviceContacts(it)
                        }
                    },
                    label = "Full Name *",
                    placeholder = "Enter name",
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isNameFocused = it.isFocused }
                )

                if (isNameFocused && suggestions.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        shape = RoundedCornerShape(radius.md),
                        color = colors.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            suggestions.forEach { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            name = suggestion.name
                                            phone = suggestion.phone
                                            viewModel.clearDeviceContactSuggestions()
                                            scope.launch {
                                                val details = viewModel.getFullContactDetails(suggestion.id)
                                                details.email?.let { email = it }
                                                details.company?.let { companyName = it }
                                                details.jobTitle?.let { jobTitle = it }
                                                details.address?.let { address = it }
                                            }
                                        }
                                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(spacing.md))
                                    Column {
                                        Text(
                                            text = suggestion.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = suggestion.phone,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (attempted && !nameValid) {
                    Text("Name is required", style = MaterialTheme.typography.labelSmall, color = colors.error)
                }

                AppTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                    label = "Phone Number *",
                    placeholder = "01XXXXXXXXX",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                if (attempted && phone.isBlank()) {
                    Text("Phone is required", style = MaterialTheme.typography.labelSmall, color = colors.error)
                } else if (attempted && !phoneValid) {
                    Text("Must be at least 10 digits", style = MaterialTheme.typography.labelSmall, color = colors.error)
                }

                AppTextField(
                    value = email,
                    onValueChange = { email = it.trim() },
                    label = "Email Address",
                    placeholder = "email@example.com",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                if (attempted && !emailValid) {
                    Text("Invalid email format", style = MaterialTheme.typography.labelSmall, color = colors.error)
                }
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
private fun AddNetworkEntityScreenPreview() {
    NexTrackTheme {
        AddNetworkEntityScreen(onBack = {})
    }
}
