package com.nazrul.nextrack.features.network

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.MemberAnalytics
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.NexTheme
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MemberDetailsScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onNavigateToDueDetails: (Long) -> Unit = {},
    viewModel: MemberDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Relationship",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = NexTheme.colors.textPrimary
                        )
                    }
                },
                actions = {
                    val state = uiState
                    if (state is MemberDetailsUiState.Success) {
                        IconButton(onClick = { onEdit(state.entity.id) }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = NexTheme.colors.primary
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is MemberDetailsUiState.Loading -> {
                RedesignedLoadingState(padding)
            }
            is MemberDetailsUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        color = NexTheme.colors.error
                    )
                }
            }
            is MemberDetailsUiState.Success -> {
                SuccessContent(
                    state = state,
                    padding = padding,
                    onNavigateToDueDetails = onNavigateToDueDetails
                )
            }
        }
    }
}

@Composable
private fun SuccessContent(
    state: MemberDetailsUiState.Success,
    padding: PaddingValues,
    onNavigateToDueDetails: (Long) -> Unit
) {
    val spacing = NexTheme.spacing
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(
            horizontal = spacing.screenHorizontal,
            vertical = spacing.lg
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.xl)
    ) {
        item {
            MemberHeader(state.entity)
        }

        item {
            QuickActions(state.entity)
        }

        item {
            FinanceOverview(
                receivable = state.totalReceivable,
                payable = state.totalPayable,
                totalValue = state.entity.totalBusinessValue
            )
        }

        item {
            AnalyticsSection(state.analytics)
        }

        if (state.entity.companyName != null || state.entity.address.isNotBlank()) {
            item {
                BusinessDetails(state.entity)
            }
        }

        if (state.entity.notes.isNotBlank()) {
            item {
                NotesSection(state.entity.notes)
            }
        }

        if (state.dues.isNotEmpty()) {
            item {
                SectionHeader("Activity Timeline", Icons.Rounded.Timeline)
            }
            items(state.dues) { due ->
                ActivityItem(due, onNavigateToDueDetails)
            }
        }
    }
}

@Composable
private fun MemberHeader(entity: NetworkEntity) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.1f))
                .border(1.dp, colors.primary.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = entity.name.take(1).uppercase(),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
        }
        
        Spacer(modifier = Modifier.width(spacing.lg))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entity.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            
            Spacer(modifier = Modifier.height(spacing.xxs))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppChip(
                    label = entity.relationshipType,
                    selected = true,
                    onClick = {},
                    selectedColor = colors.primary
                )
                
                if (entity.phone.isNotBlank()) {
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Text(
                        text = entity.phone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActions(entity: NetworkEntity) {
    val context = LocalContext.current
    val colors = NexTheme.colors
    
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (entity.phone.isNotBlank()) {
            item {
                ActionIconPill(Icons.Rounded.Call, "Call", colors.primary) {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${entity.phone}")))
                }
            }
        }
        
        val whatsapp = entity.whatsapp ?: entity.phone
        if (whatsapp.isNotBlank()) {
            item {
                ActionIconPill(Icons.AutoMirrored.Rounded.Message, "WhatsApp", colors.success) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$whatsapp")))
                }
            }
        }
        
        if (!entity.email.isNullOrBlank()) {
            item {
                ActionIconPill(Icons.Rounded.Email, "Email", colors.warning) {
                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${entity.email}")))
                }
            }
        }
    }
}

@Composable
private fun ActionIconPill(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = color.copy(alpha = 0.1f),
        contentColor = color
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FinanceOverview(
    receivable: Double,
    payable: Double,
    totalValue: Double
) {
    Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)) {
        SectionHeader("Financial Overview", Icons.Rounded.AccountBalanceWallet)
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
        ) {
            AppStatCard(
                label = "Receivable",
                value = "৳%,.0f".format(receivable),
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.SouthWest,
                valueColor = NexTheme.colors.success
            )
            AppStatCard(
                label = "Payable",
                value = "৳%,.0f".format(payable),
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.NorthEast,
                valueColor = NexTheme.colors.error
            )
        }
        
        AppStatCard(
            label = "Total Business Value",
            value = "৳%,.0f".format(totalValue),
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.PieChart,
            valueColor = NexTheme.colors.primary
        )
    }
}

@Composable
private fun AnalyticsSection(analytics: MemberAnalytics) {
    val dateFormat = remember { SimpleDateFormat("MMM yyyy", Locale.getDefault()) }
    
    Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)) {
        SectionHeader("Insights", Icons.Rounded.AutoAwesome)
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
        ) {
            AppStatCard(
                label = "Reliability",
                value = "${(analytics.paymentReliabilityScore * 100).toInt()}%",
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Verified,
                valueColor = NexTheme.colors.accent
            )
            AppStatCard(
                label = "Transactions",
                value = analytics.totalTransactions.toString(),
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                valueColor = NexTheme.colors.primary
            )
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
        ) {
            AppStatCard(
                label = "Member Since",
                value = dateFormat.format(Date(analytics.memberSince)),
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Event,
                valueColor = NexTheme.colors.textSecondary
            )
            AppStatCard(
                label = "Avg Project",
                value = "৳%,.0f".format(analytics.avgProjectValue),
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Work,
                valueColor = NexTheme.colors.primary
            )
        }
    }
}

@Composable
private fun BusinessDetails(entity: NetworkEntity) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Business Information", Icons.Rounded.Business)
        Spacer(modifier = Modifier.height(NexTheme.spacing.md))
        
        entity.companyName?.let {
            InfoRow(Icons.Rounded.BusinessCenter, it)
        }
        entity.jobTitle?.let {
            InfoRow(Icons.Rounded.WorkOutline, it)
        }
        if (entity.address.isNotBlank()) {
            InfoRow(Icons.Rounded.LocationOn, entity.address)
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = NexTheme.colors.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = NexTheme.colors.textPrimary)
    }
}

@Composable
private fun NotesSection(notes: String) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NexTheme.colors.warning.copy(alpha = 0.05f)
    ) {
        SectionHeader("Notes", Icons.AutoMirrored.Rounded.Notes)
        Spacer(modifier = Modifier.height(NexTheme.spacing.md))
        Text(text = notes, style = MaterialTheme.typography.bodyMedium, color = NexTheme.colors.textSecondary)
    }
}

@Composable
private fun ActivityItem(due: Due, onNavigateToDueDetails: (Long) -> Unit) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val isReceivable = due.type == DueType.Receivable
    val color = if (isReceivable) NexTheme.colors.success else NexTheme.colors.error
    
    AppListItem(
        headline = due.notes.ifBlank { "Transaction" },
        supportingText = dateFormat.format(Date(due.dueDate)),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isReceivable) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingContent = {
            Text(
                text = "${if (isReceivable) "+" else "-"}৳%,.0f".format(due.totalAmount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        },
        onClick = { onNavigateToDueDetails(due.id) }
    )
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            tint = NexTheme.colors.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = NexTheme.colors.textMuted
        )
    }
}

@Composable
private fun RedesignedLoadingState(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(NexTheme.spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonLoader(modifier = Modifier.size(72.dp).clip(CircleShape))
            Spacer(modifier = Modifier.width(NexTheme.spacing.lg))
            Column {
                SkeletonLoader(modifier = Modifier.width(150.dp).height(24.dp))
                Spacer(modifier = Modifier.height(NexTheme.spacing.xs))
                SkeletonLoader(modifier = Modifier.width(100.dp).height(16.dp))
            }
        }
        
        SkeletonLoader(modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(NexTheme.radius.lg)))
        SkeletonLoader(modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(NexTheme.radius.lg)))
        SkeletonLoader(modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(NexTheme.radius.lg)))
    }
}
