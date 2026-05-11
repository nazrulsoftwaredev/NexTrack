package com.nazrul.nextrack.features.wallet

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWalletScreen(
    onBack: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("") }
    
    val detectedBrand = remember(name) { detectWalletBrand(name) }
    var manualType by remember { mutableStateOf<String?>(null) }
    val currentType = manualType ?: detectedBrand?.type ?: "Physical"
    val brandColor = detectedBrand?.color ?: Primary500

    val walletTypes = listOf("Physical", "Mobile Banking", "Bank", "Goal", "Business")

    Scaffold(
        containerColor = Neutral950,
        topBar = {
            AppTopBar(
                title = "Create Wallet",
                subtitle = "Add a place where your money lives",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Neutral100)
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Background ambient light
            Box(
                modifier = Modifier
                    .size(400.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (-150).dp)
                    .background(
                        Brush.radialGradient(
                            listOf(brandColor.copy(alpha = 0.05f), Color.Transparent)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                // Live Wallet Preview
                WalletCard(
                    name = name,
                    type = currentType,
                    balance = "৳${if (balance.isEmpty()) "0.00" else balance}",
                    brandColor = brandColor,
                    accountNumber = if (currentType == "Physical") null else accountNumber,
                    modifier = Modifier.animateContentSize()
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Suggestions Section
                    if (name.isBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Suggested", style = MaterialTheme.typography.labelMedium, color = Neutral400)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 8.dp)
                            ) {
                                items(WalletBrands.take(6)) { brand ->
                                    SuggestionChip(brand) {
                                        name = brand.displayName
                                        manualType = brand.type
                                    }
                                }
                            }
                        }
                    }

                    // Premium Input: Wallet Name
                    PremiumTextField(
                        value = name,
                        onValueChange = { 
                            name = it
                            if (it.isBlank()) manualType = null
                        },
                        label = "Wallet Name",
                        placeholder = "e.g. Bkash Personal",
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Detected/Selected Type Section
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Wallet Type", style = MaterialTheme.typography.labelMedium, color = Neutral400)
                            AnimatedVisibility(
                                visible = detectedBrand != null && manualType == null,
                                enter = fadeIn() + expandHorizontally(),
                                exit = fadeOut() + shrinkHorizontally()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(brandColor.copy(alpha = 0.1f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(10.dp), tint = brandColor)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Detected", style = MaterialTheme.typography.labelSmall, color = brandColor)
                                }
                            }
                        }
                        
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(walletTypes) { type ->
                                val isSelected = currentType == type
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { manualType = type },
                                    label = { Text(type) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = brandColor.copy(alpha = 0.15f),
                                        selectedLabelColor = brandColor,
                                        containerColor = Neutral850,
                                        labelColor = Neutral500
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        selectedBorderColor = brandColor.copy(alpha = 0.3f),
                                        borderColor = Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(NexTheme.radius.full)
                                )
                            }
                        }
                    }

                    // Conditional Account Number
                    AnimatedVisibility(
                        visible = currentType != "Physical",
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        PremiumTextField(
                            value = accountNumber,
                            onValueChange = { accountNumber = it },
                            label = "Account Number",
                            placeholder = if (currentType == "Mobile Banking") "e.g. 017xxxxxxxx" else "e.g. 1234567890",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Balance Input
                    PremiumTextField(
                        value = balance,
                        onValueChange = {
                            if (it.all { char -> char.isDigit() || char == '.' }) balance = it
                        },
                        label = "Initial Balance",
                        placeholder = "0.00",
                        leadingIcon = { Text("৳", color = Neutral400, fontWeight = FontWeight.SemiBold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(40.dp))

                // Action Button
                AppButton(
                    text = "Introduce Financial Space",
                    onClick = {
                        val bal = balance.toDoubleOrNull() ?: 0.0
                        viewModel.addWallet(name, currentType, if (currentType == "Physical") null else accountNumber, bal)
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank(),
                    containerColor = brandColor,
                    contentColor = Color.White
                )
            }
        }
    }
}

@Composable
fun SuggestionChip(brand: WalletBrand, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.full),
        color = Neutral850,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(brand.color))
            Text(brand.displayName, style = MaterialTheme.typography.labelMedium, color = Neutral200)
        }
    }
}

@Composable
fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    var isFocused by remember { mutableStateOf(false) }
    
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500, fontWeight = FontWeight.Medium)
        
        Surface(
            shape = RoundedCornerShape(NexTheme.radius.lg),
            color = if (isFocused) Neutral800 else Neutral850,
            border = BorderStroke(
                width = 1.dp,
                color = if (isFocused) Primary500.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.03f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder, color = Neutral600, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = leadingIcon,
                modifier = Modifier.fillMaxWidth().onFocusChanged { isFocused = it.isFocused },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Primary400,
                    focusedTextColor = Neutral100,
                    unfocusedTextColor = Neutral200
                ),
                keyboardOptions = keyboardOptions,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
