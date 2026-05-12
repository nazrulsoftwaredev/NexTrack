package com.nazrul.nextrack.features.wallet

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*

data class WalletSuggestion(
    val name: String,
    val type: String,
    val color: Color
)

val smartSuggestions = listOf(
    WalletSuggestion("Bkash Personal", "Mobile Banking", Color(0xFFE2136E)),
    WalletSuggestion("Nagad", "Mobile Banking", Color(0xFFFF6B00)),
    WalletSuggestion("Rocket", "Mobile Banking", Color(0xFF8E44AD)),
    WalletSuggestion("Dutch Bangla Bank", "Bank", Color(0xFF1D4ED8)),
    WalletSuggestion("Brac Bank", "Bank", Color(0xFF006847)),
    WalletSuggestion("City Bank", "Bank", Color(0xFFED1C24)),
    WalletSuggestion("Cash Wallet", "Physical", Color(0xFF10B981)),
    WalletSuggestion("Savings Goal", "Goal", Color(0xFFF59E0B)),
    WalletSuggestion("Business Account", "Business", Color(0xFFEF4444)),
    WalletSuggestion("Petty Cash", "Physical", Color(0xFF6B7280))
)

fun detectWalletType(input: String): String {
    val text = input.lowercase()
    return when {
        listOf("bkash", "nagad", "rocket", "upay", "mfs").any { text.contains(it) } -> "Mobile Banking"
        listOf("bank", "dbbl", "brac", "city", "ebl", "scb", "hsbc").any { text.contains(it) } -> "Bank"
        listOf("goal", "saving", "future", "target").any { text.contains(it) } -> "Goal"
        listOf("business", "office", "shop", "work").any { text.contains(it) } -> "Business"
        else -> "Physical"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWalletScreen(
    onBack: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("") }
    
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    val detectedBrand = remember(name) { detectWalletBrand(name) }
    var manualType by remember { mutableStateOf<String?>(null) }
    val currentType = manualType ?: detectWalletType(name)
    val brandColor = detectedBrand?.color ?: colors.primary

    val filteredSuggestions = remember(name) {
        if (name.isBlank()) {
            smartSuggestions.take(4)
        } else {
            smartSuggestions.filter {
                it.name.contains(name, ignoreCase = true) && it.name.lowercase() != name.lowercase()
            }.take(6)
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            AppTopBar(
                title = "New Wallet",
                subtitle = "Fast and secure setup",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.background.copy(alpha = 0.95f),
                tonalElevation = 8.dp
            ) {
                Box(Modifier.padding(spacing.screenPadding).padding(bottom = spacing.md)) {
                    Button(
                        onClick = {
                            val bal = balance.toDoubleOrNull() ?: 0.0
                            viewModel.addWallet(name, currentType, if (currentType == "Physical") null else accountNumber, bal)
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brandColor,
                            contentColor = Color.White,
                            disabledContainerColor = brandColor.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Text("Create Financial Space", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenPadding, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Search Input with Smart Suggestions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PremiumSearchInput(
                    value = name,
                    onValueChange = { 
                        name = it
                        if (it.isBlank()) manualType = null
                    },
                    placeholder = "What's the wallet name?",
                    brandColor = brandColor
                )

                // YouTube Style Suggestion Dropdown
                AnimatedVisibility(
                    visible = filteredSuggestions.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
                    ) {
                        Column {
                            filteredSuggestions.forEach { suggestion ->
                                SuggestionItem(
                                    suggestion = suggestion,
                                    onClick = {
                                        name = suggestion.name
                                        manualType = suggestion.type
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Compact Preview and Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WalletCard(
                    name = name,
                    type = currentType,
                    balance = "৳${if (balance.isEmpty()) "0.00" else balance}",
                    brandColor = brandColor,
                    accountNumber = if (currentType == "Physical") null else accountNumber,
                    modifier = Modifier.weight(0.6f).scale(0.9f),
                    isLarge = false
                )
                
                Column(
                    modifier = Modifier.weight(0.4f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Auto Detected", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Surface(
                        shape = RoundedCornerShape(NexTheme.radius.full),
                        color = brandColor.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, brandColor.copy(alpha = 0.2f))
                    ) {
                        Text(
                            currentType,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = brandColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Other Inputs
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AnimatedVisibility(visible = currentType != "Physical") {
                    PremiumTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it },
                        label = "Account Number",
                        placeholder = "e.g. 017xxxxxxxx",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                PremiumTextField(
                    value = balance,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() || char == '.' }) balance = it
                    },
                    label = "Starting Balance",
                    placeholder = "0.00",
                    leadingIcon = { Text("৳", color = colors.textSecondary, fontWeight = FontWeight.SemiBold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
            
            Spacer(Modifier.height(100.dp)) // Padding for sticky button
        }
    }
}

@Composable
fun SuggestionItem(
    suggestion: WalletSuggestion,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors

    Surface(
        onClick = onClick,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(suggestion.color)
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    suggestion.name,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    suggestion.type,
                    color = colors.textMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
fun PremiumSearchInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    brandColor: Color
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = NexTheme.colors
    
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isFocused) colors.surfaceVariant.copy(alpha = 0.3f) else colors.surface.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isFocused) brandColor.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.03f)
        ),
        modifier = Modifier.fillMaxWidth().height(58.dp)
    ) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = colors.textMuted, style = MaterialTheme.typography.bodyLarge) },
            modifier = Modifier.fillMaxWidth().onFocusChanged { isFocused = it.isFocused },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = brandColor,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary
            ),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
        )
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
    val colors = NexTheme.colors
    
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, fontWeight = FontWeight.Medium)
        
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isFocused) colors.surfaceVariant.copy(alpha = 0.2f) else colors.surface.copy(alpha = 0.4f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isFocused) colors.primary.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.03f)
            ),
            modifier = Modifier.fillMaxWidth().height(58.dp)
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder, color = colors.textMuted, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = leadingIcon,
                modifier = Modifier.fillMaxWidth().onFocusChanged { isFocused = it.isFocused },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = colors.primary,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                keyboardOptions = keyboardOptions,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

// Helper to scale components
@Composable
fun Modifier.scale(scale: Float): Modifier = this.then(
    Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
)
