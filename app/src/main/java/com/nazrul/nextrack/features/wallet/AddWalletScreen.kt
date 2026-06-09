package com.nazrul.nextrack.features.wallet

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

private fun detectWalletType(input: String): String {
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
    viewModel: WalletViewModel = hiltViewModel(),
) {
    var name by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("") }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val detectedBrand = remember(name) { detectWalletBrand(name) }
    var manualType by remember { mutableStateOf<String?>(null) }
    
    val currentType = remember(name, manualType) {
        manualType ?: detectedBrand?.type ?: detectWalletType(name)
    }
    val brandColor = detectedBrand?.color ?: colors.primary

    val filteredSuggestions = remember(name) {
        if (name.isBlank()) {
            WalletBrands.take(4)
        } else {
            WalletBrands.filter {
                it.displayName.contains(name, ignoreCase = true) && it.displayName.lowercase() != name.lowercase()
            }.take(6)
        }
    }

    NexTrackScaffold(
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
                tonalElevation = spacing.sm
            ) {
                Box(Modifier.padding(spacing.screenPadding).padding(bottom = spacing.md)) {
                    AppButton(
                        onClick = {
                            val bal = balance.toDoubleOrNull() ?: 0.0
                            viewModel.addWallet(name, currentType, if (currentType == "Physical") null else accountNumber, bal)
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                        enabled = name.isNotBlank(),
                        containerColor = brandColor,
                        contentColor = Color.White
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
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            // Section 1: Preview
            ModernSection(title = "WALLET PREVIEW") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    WalletCard(
                        name = name,
                        type = currentType,
                        balance = balance.toDoubleOrNull()?.formatToBDT() ?: "৳0",
                        brandColor = brandColor,
                        accountNumber = if (currentType == "Physical") null else accountNumber,
                        isLarge = true
                    )
                }
            }

            // Section 2: Wallet Type Selection
            ModernSection(title = "WALLET TYPE") {
                FilterChipGroup(
                    items = listOf("Physical", "Bank", "Mobile Banking", "Business", "Goal"),
                    selected = currentType,
                    onSelect = { manualType = it },
                    labelOf = { it }
                )
            }

            // Section 3: Identity
            ModernSection(title = "WALLET IDENTITY") {
                AppTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isBlank()) manualType = null
                    },
                    label = "Wallet Name",
                    placeholder = "e.g. My Savings, bKash",
                    brandColor = brandColor
                )

                AnimatedVisibility(
                    visible = (filteredSuggestions.isNotEmpty() && name.isNotBlank() && detectedBrand == null),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(radius.xl),
                        color = colors.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            filteredSuggestions.forEach { brand ->
                                SuggestionItem(
                                    suggestion = SuggestionItemData(
                                        id = brand.name,
                                        title = brand.displayName,
                                        subtitle = brand.type,
                                        color = brand.color
                                    ),
                                    onClick = {
                                        name = brand.displayName
                                        manualType = brand.type
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Section 4: Financials
            ModernSection(title = "FINANCIAL DETAILS") {
                AnimatedVisibility(visible = currentType != "Physical") {
                    Column {
                        AppTextField(
                            value = accountNumber,
                            onValueChange = { accountNumber = it },
                            label = "Account Number",
                            placeholder = "e.g. 017xxxxxxxx",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            brandColor = brandColor
                        )
                        Spacer(modifier = Modifier.height(spacing.md))
                    }
                }

                AppTextField(
                    value = balance,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() || char == '.' }) balance = it
                    },
                    label = "Starting Balance",
                    placeholder = "0.00",
                    leadingIcon = { Text("৳", color = colors.textSecondary, fontWeight = FontWeight.SemiBold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    brandColor = brandColor
                )
            }

            Spacer(Modifier.height(100.dp)) // Padding for sticky button
        }
    }
}

@Composable
private fun ModernSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    val radius = NexTheme.radius

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = spacing.xs)
        )

        Surface(
            shape = RoundedCornerShape(radius.xl),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                content = content
            )
        }
    }
}

// Helper to scale components
private fun Modifier.scale(scale: Float): Modifier = this.then(
    Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
)
