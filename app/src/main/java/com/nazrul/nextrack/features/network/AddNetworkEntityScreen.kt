package com.nazrul.nextrack.features.network

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNetworkEntityScreen(
    onBack: () -> Unit,
    viewModel: NetworkViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Client") }
    var phone by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "New Contact",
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
            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "Full Name",
                placeholder = "e.g. John Doe",
                modifier = Modifier.fillMaxWidth()
            )

            AppTextField(
                value = type,
                onValueChange = { type = it },
                label = "Relationship Type",
                placeholder = "e.g. Client, Vendor, Friend",
                modifier = Modifier.fillMaxWidth()
            )

            AppTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone Number",
                placeholder = "01xxxxxxxxx",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            Spacer(Modifier.weight(1f))

            AppButton(
                text = "Add to Network",
                onClick = {
                    viewModel.addEntity(name, type, phone)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && phone.isNotBlank()
            )
        }
    }
}



