package com.nazrul.nextrack.features.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNetworkEntityScreen(
    onBack: () -> Unit,
    viewModel: NetworkViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var relationshipType by rememberSaveable { mutableStateOf("Client") }
    var companyName by rememberSaveable { mutableStateOf("") }
    var jobTitle by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var attempted by rememberSaveable { mutableStateOf(false) }

    // Validation computed from current state
    val nameValid = name.isNotBlank()
    val phoneValid = phone.length >= 10
    val emailValid = email.isBlank() || android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    val formValid = nameValid && phoneValid && emailValid

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "New Contact",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenPadding)
                    .padding(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.lg)
            ) {
                Spacer(Modifier.height(spacing.sm))

                // Avatar preview
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(72.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (name.isNotBlank()) {
                            Text(name.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = colors.primary, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Person, null, Modifier.size(32.dp), tint = colors.primary.copy(alpha = 0.5f))
                        }
                    }
                }

                // Name
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    AppTextField(value = name, onValueChange = { name = it }, label = "Name *", placeholder = "Full name", modifier = Modifier.fillMaxWidth())
                    if (attempted && !nameValid) Text("Name is required", style = MaterialTheme.typography.labelSmall, color = colors.error)
                }

                // Phone
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    AppTextField(value = phone, onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } }, label = "Phone *", placeholder = "01XXXXXXXXX", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    if (attempted && phone.isBlank()) Text("Phone is required", style = MaterialTheme.typography.labelSmall, color = colors.error)
                    else if (attempted && !phoneValid) Text("Must be at least 10 digits", style = MaterialTheme.typography.labelSmall, color = colors.error)
                }

                // Email
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    AppTextField(value = email, onValueChange = { email = it.trim() }, label = "Email", placeholder = "email@example.com", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                    if (attempted && !emailValid) Text("Invalid email format", style = MaterialTheme.typography.labelSmall, color = colors.error)
                }

                // Relationship type
                FilterSection("Relationship") {
                    FilterChipGroup(
                        items = listOf("Client", "Vendor", "Friend", "Corporate", "Family", "Event"),
                        selected = relationshipType,
                        onSelect = { relationshipType = it ?: "Client" },
                        labelOf = { it }
                    )
                }

                // More details toggle
                TextButton(onClick = { showMore = !showMore }, modifier = Modifier.fillMaxWidth()) {
                    Icon(if (showMore) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, Modifier.size(18.dp), tint = colors.primary)
                    Spacer(Modifier.width(spacing.xs))
                    Text(if (showMore) "Less details" else "More details", color = colors.primary)
                }

                AnimatedVisibility(visible = showMore, enter = expandVertically(), exit = shrinkVertically()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                        AppTextField(value = companyName, onValueChange = { companyName = it }, label = "Company", placeholder = "Company name", modifier = Modifier.fillMaxWidth())
                        AppTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = "Role", placeholder = "Job title", modifier = Modifier.fillMaxWidth())
                        AppTextField(value = address, onValueChange = { address = it }, label = "Address", placeholder = "City, Country", modifier = Modifier.fillMaxWidth())
                        AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes", placeholder = "Additional notes...", singleLine = false, modifier = Modifier.fillMaxWidth().height(100.dp))
                    }
                }
            }

            // Sticky save button
            Surface(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                color = colors.background.copy(alpha = 0.96f)
            ) {
                Box(Modifier.navigationBarsPadding().padding(horizontal = spacing.screenPadding, vertical = spacing.md)) {
                    AppButton(
                        text = "Save Contact",
                        enabled = !attempted || formValid,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            attempted = true
                            if (!formValid) return@AppButton
                            viewModel.addEntity(NetworkEntity(
                                name = name.trim(),
                                phone = phone.trim(),
                                whatsapp = phone.trim().ifBlank { null },
                                email = email.ifBlank { null },
                                relationshipType = relationshipType,
                                companyName = companyName.ifBlank { null },
                                jobTitle = jobTitle.ifBlank { null },
                                address = address.trim(),
                                notes = notes.trim()
                            ))
                            onBack()
                        }
                    )
                }
            }
        }
    }
}
