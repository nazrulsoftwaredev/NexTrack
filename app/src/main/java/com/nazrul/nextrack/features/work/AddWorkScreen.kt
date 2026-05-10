package com.nazrul.nextrack.features.work

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppDropdown
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.Primary
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkScreen(
    date: Long = System.currentTimeMillis(),
    onBack: () -> Unit,
    viewModel: AddWorkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(date) {
        viewModel.setDate(date)
    }
    
    var title by remember { mutableStateOf("") }
    var selectedEntity by remember { mutableStateOf<NetworkEntity?>(null) }
    var category by remember { mutableStateOf("Repair") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Scheduled") }

    val statusOptions = listOf("Scheduled", "In Progress", "Completed", "Pending")
    val dateFormat = remember { SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault()) }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "New Work Log",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Date Info
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Scheduled For",
                        style = MaterialTheme.typography.labelMedium,
                        color = Primary
                    )
                    Text(
                        text = dateFormat.format(Date(uiState.date)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            AppTextField(
                value = title,
                onValueChange = { title = it },
                label = "Work Title",
                placeholder = "e.g., Office Laptop Maintenance",
                modifier = Modifier.fillMaxWidth()
            )

            AppDropdown(
                label = "Person / Client",
                options = uiState.networkEntities,
                selectedOption = selectedEntity,
                onOptionSelected = { selectedEntity = it },
                optionToString = { it.name },
                placeholder = "Select from Network",
                modifier = Modifier.fillMaxWidth()
            )

            AppTextField(
                value = location,
                onValueChange = { location = it },
                label = "Location",
                placeholder = "Where is the work done?",
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AppTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = "Category",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    AppDropdown(
                        label = "Status",
                        options = statusOptions,
                        selectedOption = status,
                        onOptionSelected = { status = it },
                        optionToString = { it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            AppTextField(
                value = description,
                onValueChange = { description = it },
                label = "Notes / Description",
                placeholder = "Add any specific details...",
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            AppButton(
                text = "Confirm and Save",
                onClick = {
                    selectedEntity?.let {
                        viewModel.saveWork(
                            networkEntityId = it.id,
                            title = title,
                            category = category,
                            description = description,
                            status = status,
                            location = location
                        )
                        onBack()
                    }
                },
                enabled = title.isNotBlank() && selectedEntity != null,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
