package com.nazrul.nextrack.features.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.AppSettings
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.textField.SearchSuggestionTextField
import com.nazrul.nextrack.core.ui.components.SuggestionItem
import com.nazrul.nextrack.core.ui.components.SuggestionItemData
import com.nazrul.nextrack.core.ui.theme.*

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToItems: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToWorkflow: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToSmsAutomation: () -> Unit,
    onNavigateToDataStorage: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToQuickDue: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var showContent by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { showContent = true }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Settings",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NexTheme.spacing.screenPadding)
                .padding(bottom = 120.dp)
        ) {
            Spacer(Modifier.height(spacing.md))

            // ─── ACCOUNT & PROFILE ───
            StaggeredEntrance(visible = showContent, index = 0) {
                SettingsSection(title = "Account") {
                    NavigationRow(Icons.Default.Person, "Profile", "Name, email & security", onNavigateToProfile)
                    NavigationRow(Icons.Default.Inventory2, "Items", "Manage quick-add presets", onNavigateToItems)
                    NavigationRow(Icons.Default.Route, "Workflows", "Custom status & categories", onNavigateToWorkflow)
                }
            }

            Spacer(Modifier.height(spacing.lg))

            // ─── PREFERENCES ───
            StaggeredEntrance(visible = showContent, index = 1) {
                SettingsSection(title = "Preferences") {
                    NavigationRow(Icons.Default.Notifications, "Notifications", "Alerts & reminders", onNavigateToNotifications)
                    NavigationRow(Icons.Default.Sms, "SMS Automation", "Auto-import & scanning", onNavigateToSmsAutomation)
                    NavigationRow(Icons.Default.Palette, "Appearance", "Currency & theme", onNavigateToAppearance)
                    NavigationRow(Icons.Default.Flag, "Quick Due", "Due store & item settings", onNavigateToQuickDue)
                }
            }

            Spacer(Modifier.height(spacing.lg))

            // ─── DATA & SYSTEM ───
            StaggeredEntrance(visible = showContent, index = 2) {
                SettingsSection(title = "System") {
                    NavigationRow(Icons.Default.Storage, "Data & Storage", "Backup, restore & cache", onNavigateToDataStorage)
                    NavigationRow(Icons.Default.Backup, "Backup & Restore", "Export & import backups", onNavigateToBackup)
                    NavigationRow(Icons.Default.Info, "About", "App version & info", onNavigateToAbout)
                    NavigationRow(Icons.Default.Logout, "Logout", "Sign out of your account") {
                        showLogoutConfirm = true
                    }
                }
            }
        }
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = "Logout",
            message = "Are you sure you want to log out?",
            confirmText = "Logout",
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }
}

@Composable
fun AboutSettingsScreen(
    onBack: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "About",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = NexTheme.spacing.screenPadding).padding(bottom = 40.dp)
        ) {
            Spacer(Modifier.height(spacing.lg))
            SettingsSection(title = "Application") {
                InfoRow(Icons.Default.Info, "App Name", "NexTrack")
                InfoRow(Icons.Default.Numbers, "Version", "1.0.0")
                InfoRow(Icons.Default.Code, "Build Type", "Debug")
            }

            Spacer(Modifier.height(spacing.xxl))

            SettingsSection(title = "System Info") {
                InfoRow(Icons.Default.Memory, "Architecture", "Multi-module • Hilt • Room")
                InfoRow(Icons.Default.PhoneAndroid, "Platform", "Android 7.0+ (API 24)")
                InfoRow(Icons.Default.Storage, "SMS Parsers", "bKash • Nagad • DBBL • BRAC")
            }
        }
    }
}

@Composable
fun NotificationPreferencesScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showAmountEditor by remember { mutableStateOf(false) }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Notification Settings",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = NexTheme.spacing.screenPadding).padding(bottom = 40.dp)
        ) {
            Spacer(Modifier.height(spacing.lg))
            SettingsSection(title = "Alerts") {
                ToggleRow(Icons.Default.NotificationsActive, "Transaction Alerts", "Notify for transactions above ${settings.currencySymbol}${settings.minAlertAmount}", settings.transactionAlerts) {
                    viewModel.updateSettings { it.copy(transactionAlerts = !it.transactionAlerts) }
                }
                ValueRow(Icons.Default.Money, "Min Alert Amount", "${settings.currencySymbol}${settings.minAlertAmount}") {
                    showAmountEditor = !showAmountEditor
                }
                if (showAmountEditor) {
                    AmountEditor(settings.minAlertAmount, settings.currencySymbol) { amount ->
                        viewModel.updateSettings { it.copy(minAlertAmount = amount) }
                    }
                }
                ToggleRow(Icons.Default.Warning, "Spending Alerts", "Alert when spending exceeds average", settings.spendingAlerts) {
                    viewModel.updateSettings { it.copy(spendingAlerts = !it.spendingAlerts) }
                }
                ToggleRow(Icons.Default.AccountBalance, "Low Balance Warning", "Alert when balance drops below ${settings.currencySymbol}500", settings.lowBalanceWarning) {
                    viewModel.updateSettings { it.copy(lowBalanceWarning = !it.lowBalanceWarning) }
                }
            }

            Spacer(Modifier.height(spacing.xxl))

            SettingsSection(title = "Reminders") {
                ToggleRow(Icons.Default.Summarize, "Daily Summary", "Financial digest at ${formatTime(settings.summaryHour, settings.summaryMinute)}", settings.dailySummary) {
                    viewModel.updateSettings { it.copy(dailySummary = !it.dailySummary) }
                }
                ToggleRow(Icons.Default.Alarm, "Reminders", "Upcoming works, workflows, dues & goals", settings.reminders) {
                    viewModel.updateSettings { it.copy(reminders = !it.reminders) }
                }
                ToggleRow(Icons.Default.EventBusy, "Overdue Alerts", "Notify for passed deadlines", settings.overdueDueAlerts) {
                    viewModel.updateSettings { it.copy(overdueDueAlerts = !it.overdueDueAlerts) }
                }
            }
        }
    }
}

@Composable
fun SmsAutomationSettingsScreen(
    onBack: () -> Unit,
    onNavigateToSmsTest: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showSendersExpanded by remember { mutableStateOf(false) }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "SMS Automation",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = NexTheme.spacing.screenPadding).padding(bottom = 40.dp)
        ) {
            Spacer(Modifier.height(spacing.lg))
            SettingsSection(title = "Detection") {
                ToggleRow(Icons.Default.Sms, "SMS Auto-Import", "Auto-create transactions from SMS", settings.smsAutoImport) {
                    viewModel.updateSettings { it.copy(smsAutoImport = !it.smsAutoImport) }
                }
                ToggleRow(Icons.Default.FlashOn, "Real-time Detection", "Process SMS instantly", settings.smsRealtime, enabled = settings.smsAutoImport) {
                    viewModel.updateSettings { it.copy(smsRealtime = !it.smsRealtime) }
                }
                ToggleRow(Icons.Default.Schedule, "Background Scan", "Periodic inbox scan", settings.smsBackgroundScan, enabled = settings.smsAutoImport) {
                    viewModel.updateSettings { it.copy(smsBackgroundScan = !it.smsBackgroundScan) }
                }
            }

            Spacer(Modifier.height(spacing.xxl))

            SettingsSection(title = "Providers") {
                NavigationRow(Icons.Default.FilterList, "Allowed Senders (${settings.smsAllowedSenders.size})", "Banks & Wallets", { showSendersExpanded = !showSendersExpanded })
                if (showSendersExpanded) {
                    SenderChips(settings.smsAllowedSenders) { senders ->
                        viewModel.updateSettings { it.copy(smsAllowedSenders = senders) }
                    }
                }
                NavigationRow(Icons.Default.Science, "SMS Test Lab", "Test with sample messages", onNavigateToSmsTest)
            }
        }
    }
}

@Composable
fun DataStorageSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val showDataClearedToast by viewModel.showDataClearedToast.collectAsStateWithLifecycle()
    
    var showClearDataDialog by remember { mutableStateOf(false) }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Data & Storage",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        },
        snackbarHost = {
            if (showDataClearedToast) {
                Snackbar(
                    modifier = Modifier.padding(spacing.lg),
                    containerColor = colors.success,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(radius.md)
                ) {
                    Text("All application data cleared")
                }
                LaunchedEffect(showDataClearedToast) {
                    kotlinx.coroutines.delay(2000)
                    viewModel.dismissToast()
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = NexTheme.spacing.screenPadding).padding(bottom = 40.dp)
        ) {
            Spacer(Modifier.height(spacing.lg))
            SettingsSection(title = "Maintenance") {
                ToggleRow(Icons.Default.Archive, "Auto-Archive", "Archive old transactions weekly", settings.autoArchive) {
                    viewModel.updateSettings { it.copy(autoArchive = !it.autoArchive) }
                }
                ToggleRow(Icons.Default.Verified, "Balance Reconciliation", "Verify wallet balances daily", settings.balanceReconciliation) {
                    viewModel.updateSettings { it.copy(balanceReconciliation = !it.balanceReconciliation) }
                }
            }

            Spacer(Modifier.height(spacing.xxl))

            SettingsSection(title = "Danger Zone") {
                ActionRow(Icons.Default.DeleteForever, "Clear All Data", "Wipe all local database tables", "Wipe") {
                    showClearDataDialog = true
                }
            }
        }
    }

    if (showClearDataDialog) {
        ConfirmDialog(
            "Wipe All Data?", 
            "This will permanently delete all local transactions, contacts, and work logs. THIS CANNOT BE UNDONE.", 
            "Wipe Everything", 
            { 
                showClearDataDialog = false
                viewModel.clearAllData() 
            }, 
            { showClearDataDialog = false }
        )
    }
}

@Composable
fun AppearanceSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val settings by viewModel.settings.collectAsStateWithLifecycle()

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Appearance",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = NexTheme.spacing.screenPadding).padding(bottom = 40.dp)
        ) {
            Spacer(Modifier.height(spacing.lg))

            SettingsSection(title = "Appearance") {
                DropdownRow(
                    icon = Icons.Default.DarkMode,
                    title = "Theme Mode",
                    currentValue = settings.themeMode,
                    options = listOf("System", "Light", "Dark")
                ) { value ->
                    viewModel.updateSettings { it.copy(themeMode = value) }
                }
            }

            Spacer(Modifier.height(spacing.xxl))

            SettingsSection(title = "Regional") {
                DropdownRow(Icons.Default.CurrencyExchange, "Currency Symbol", settings.currencySymbol, AppSettings.CURRENCY_OPTIONS) { value ->
                    viewModel.updateSettings { it.copy(currencySymbol = value) }
                }
                DropdownRow(Icons.Default.Tag, "Number Format", AppSettings.NUMBER_FORMAT_OPTIONS.first { it.first == settings.numberFormat }.second, AppSettings.NUMBER_FORMAT_OPTIONS.map { it.second }) { value ->
                    val key = AppSettings.NUMBER_FORMAT_OPTIONS.first { it.second == value }.first
                    viewModel.updateSettings { it.copy(numberFormat = key) }
                }
            }

            Spacer(Modifier.height(spacing.xxl))

            SettingsSection(title = "Feedback") {
                ToggleRow(Icons.Default.Vibration, "Haptic Feedback", "Tactile responses on interactions", settings.hapticFeedback) {
                    viewModel.updateSettings { it.copy(hapticFeedback = !it.hapticFeedback) }
                }
            }
        }
    }
}

// ─── Reusable Components ───

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(Modifier.animateContentSize()) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(start = spacing.sm, bottom = spacing.sm)
        )
        Surface(
            shape = RoundedCornerShape(radius.lg),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.8f))
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = spacing.xs), content = content)
        }
    }
}

@Composable
private fun IconBackdrop(
    icon: ImageVector,
    containerColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector, title: String, subtitle: String,
    checked: Boolean, enabled: Boolean = true, onToggle: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onToggle).padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val containerColor = if (enabled) colors.primary.copy(alpha = 0.10f) else colors.border.copy(alpha = 0.5f)
        val iconColor = if (enabled) colors.primary else colors.textMuted
        IconBackdrop(icon = icon, containerColor = containerColor, iconColor = iconColor)
        Spacer(Modifier.width(spacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = if (enabled) colors.textPrimary else colors.textMuted, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        Spacer(Modifier.width(spacing.sm))
        Switch(
            checked = checked, onCheckedChange = { onToggle() }, enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.primary, checkedThumbColor = Color.White,
                uncheckedTrackColor = colors.border, uncheckedThumbColor = colors.textSecondary
            )
        )
    }
}

@Composable
private fun ValueRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBackdrop(icon = icon, containerColor = colors.primary.copy(alpha = 0.10f), iconColor = colors.primary)
        Spacer(Modifier.width(spacing.md))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(spacing.xs))
        Icon(Icons.Default.Edit, null, tint = colors.textMuted, modifier = Modifier.size(spacing.lg))
    }
}

@Composable
private fun NavigationRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isLogout = title == "Logout"
        val containerColor = if (isLogout) colors.error.copy(alpha = 0.10f) else colors.primary.copy(alpha = 0.10f)
        val iconColor = if (isLogout) colors.error else colors.primary
        IconBackdrop(icon = icon, containerColor = containerColor, iconColor = iconColor)
        Spacer(Modifier.width(spacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = if (isLogout) colors.error else colors.textPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        Icon(Icons.Default.ChevronRight, null, tint = colors.textMuted, modifier = Modifier.size(spacing.xl))
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, buttonText: String, onClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Row(
        Modifier.fillMaxWidth().padding(horizontal = spacing.lg, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isWipe = title.contains("Clear") || title.contains("Wipe")
        val accentColor = if (isWipe) colors.error else colors.warning
        IconBackdrop(icon = icon, containerColor = accentColor.copy(alpha = 0.10f), iconColor = accentColor)
        Spacer(Modifier.width(spacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        Spacer(Modifier.width(spacing.sm))
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(radius.sm),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
            contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.xs),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor)
        ) {
            Text(buttonText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, title: String, value: String) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        Modifier.fillMaxWidth().padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBackdrop(icon = icon, containerColor = colors.secondary.copy(alpha = 0.10f), iconColor = colors.secondary)
        Spacer(Modifier.width(spacing.md))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Text(value, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}

@Composable
private fun DropdownRow(icon: ImageVector, title: String, currentValue: String, options: List<String>, onSelect: (String) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable { expanded = true }.padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBackdrop(icon = icon, containerColor = colors.primary.copy(alpha = 0.10f), iconColor = colors.primary)
        Spacer(Modifier.width(spacing.md))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Box {
            Text(currentValue, style = MaterialTheme.typography.bodyMedium, color = colors.primary, fontWeight = FontWeight.Medium)
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, color = if (option == currentValue) colors.primary else colors.textPrimary) },
                        onClick = { onSelect(option); expanded = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun AmountEditor(currentAmount: Int, currency: String, onAmountChange: (Int) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val presets = listOf(1000, 2000, 5000, 10000, 20000, 50000)
    Column(Modifier.fillMaxWidth().padding(horizontal = spacing.lg, vertical = spacing.sm)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            presets.forEach { amount ->
                val selected = amount == currentAmount
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(radius.sm)).clickable { onAmountChange(amount) },
                    shape = RoundedCornerShape(radius.sm),
                    color = if (selected) colors.primary.copy(alpha = 0.15f) else colors.surface,
                    border = BorderStroke(1.dp, if (selected) colors.primary.copy(alpha = 0.4f) else Color.Transparent)
                ) {
                    Text(
                        "$currency$amount",
                        modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.sm),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.primary else colors.textSecondary,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun SenderChips(currentSenders: Set<String>, onUpdate: (Set<String>) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val allSenders = AppSettings.DEFAULT_SENDERS.toList()
    Column(Modifier.fillMaxWidth().padding(horizontal = spacing.lg, vertical = spacing.sm)) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            allSenders.forEach { sender ->
                val selected = sender in currentSenders
                FilterChip(
                    selected = selected,
                    onClick = {
                        val updated = if (selected) currentSenders - sender else currentSenders + sender
                        onUpdate(updated)
                    },
                    label = { Text(sender, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primary.copy(alpha = 0.15f),
                        selectedLabelColor = colors.primary,
                        containerColor = colors.surface,
                        labelColor = colors.textSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true, selected = selected,
                        selectedBorderColor = colors.primary.copy(alpha = 0.3f),
                        borderColor = Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
private fun ConfirmDialog(title: String, message: String, confirmText: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm, colors = ButtonDefaults.textButtonColors(contentColor = colors.warning)) {
                Text(confirmText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary)) {
                Text("Cancel")
            }
        }
    )
}

private fun formatTime(hour: Int, minute: Int): String {
    val h = if (hour > 12) hour - 12 else if (hour == 0) 12 else hour
    val amPm = if (hour >= 12) "PM" else "AM"
    return "$h:${minute.toString().padStart(2, '0')} $amPm"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickDueSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val contacts by viewModel.allContacts.collectAsStateWithLifecycle()

    var selectedStoreId by remember { mutableStateOf(0L) }
    var selectedStoreName by remember { mutableStateOf("") }
    var storeQuery by remember { mutableStateOf("") }
    var showSuggestions by remember { mutableStateOf(false) }

    var itemName by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf("") }

    // Sync state when settings are loaded
    LaunchedEffect(settings, contacts) {
        if (selectedStoreId == 0L && settings.quickDueStoreId != 0L) {
            selectedStoreId = settings.quickDueStoreId
            val matched = contacts.find { it.id == settings.quickDueStoreId }
            if (matched != null) {
                selectedStoreName = matched.name
                storeQuery = matched.name
            }
        }
        if (itemName.isEmpty()) {
            itemName = settings.quickDueItemName
        }
        if (itemPrice.isEmpty() && settings.quickDueItemPrice > 0.0) {
            itemPrice = settings.quickDueItemPrice.toString()
        }
    }

    val filteredContacts by remember(storeQuery, contacts) {
        derivedStateOf {
            if (storeQuery.isBlank()) contacts.take(6)
            else contacts.filter { it.name.contains(storeQuery, true) }.take(8)
        }
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Quick Due Settings",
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
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.imePadding()
            ) {
                AppButton(
                    text = "Save Settings",
                    enabled = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md)
                        .navigationBarsPadding()
                        .height(56.dp),
                    onClick = {
                        val price = itemPrice.toDoubleOrNull() ?: 0.0
                        if (selectedStoreId == 0L) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Please select a store")
                        } else if (itemName.isBlank()) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Item name cannot be empty")
                        } else if (price <= 0.0) {
                            com.nazrul.nextrack.core.ui.components.ToastChannel.error("Item price must be greater than zero")
                        } else {
                            viewModel.updateSettings {
                                it.copy(
                                    quickDueStoreId = selectedStoreId,
                                    quickDueItemName = itemName.trim(),
                                    quickDueItemPrice = price
                                )
                            }
                            com.nazrul.nextrack.core.ui.components.ToastChannel.success("Quick Due configured successfully")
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
                .padding(horizontal = spacing.screenPadding)
                .padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Spacer(Modifier.height(spacing.sm))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(radius.xl),
                color = colors.primary.copy(alpha = 0.08f)
            ) {
                Column(
                    modifier = Modifier.padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Text(
                        text = "Quick Due Add",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                    Text(
                        text = "Configure a store and item that you frequently add to. When clicking 'Quick Due Add' on your dashboard, this item will automatically be added.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                }
            }

            // Store Selection
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Text(
                    text = "Select Due Store",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                SearchSuggestionTextField(
                    value = if (selectedStoreId != 0L && storeQuery == selectedStoreName) selectedStoreName else storeQuery,
                    onValueChange = {
                        storeQuery = it
                        if (it != selectedStoreName) {
                            selectedStoreId = 0L
                            selectedStoreName = ""
                        }
                        showSuggestions = true
                    },
                    label = "Store/Company Name",
                    placeholder = "Search contact...",
                    showSuggestions = showSuggestions && selectedStoreId == 0L,
                    onSuggestionsDismiss = { showSuggestions = false },
                    suggestions = {
                        filteredContacts.forEach { contact ->
                            SuggestionItem(
                                suggestion = SuggestionItemData(
                                    id = contact.id.toString(),
                                    title = contact.name,
                                    subtitle = contact.relationshipType,
                                    color = colors.primary
                                ),
                                onClick = {
                                    selectedStoreId = contact.id
                                    selectedStoreName = contact.name
                                    storeQuery = contact.name
                                    showSuggestions = false
                                }
                            )
                        }
                    },
                    leadingIcon = Icons.Default.Store
                )
            }

            // Item Name
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Text(
                    text = "Item Name",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                AppTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = "Item Name",
                    placeholder = "e.g. Weekly Grocery, DESCO Bill",
                    leadingIcon = { Icon(Icons.Default.Label, null, tint = colors.textSecondary) }
                )
            }

            // Item Price
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Text(
                    text = "Unit Price",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                AppTextField(
                    value = itemPrice,
                    onValueChange = { itemPrice = it },
                    label = "Price",
                    placeholder = "e.g. 500",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = { Icon(Icons.Default.AttachMoney, null, tint = colors.textSecondary) }
                )
            }
        }
    }
}

