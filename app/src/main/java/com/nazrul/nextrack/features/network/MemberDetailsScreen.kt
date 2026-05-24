package com.nazrul.nextrack.features.network

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.MemberAnalytics
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.NexTheme
import java.text.SimpleDateFormat
import java.util.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailsScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onNavigateToDueDetails: (Long) -> Unit = {},
    viewModel: MemberDetailsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Client Profile",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    val state = uiState
                    if (state is MemberDetailsUiState.Success) {
                        IconButton(onClick = { onEdit(state.entity.id) }) {
                            Icon(Icons.Rounded.Edit, "Edit Contact", tint = colors.primary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is MemberDetailsUiState.Loading -> LoadingState(padding)
            is MemberDetailsUiState.Success -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(bottom = spacing.xxxl),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxl)
                ) {
                    item {
                        MemberProfileHeader(state.entity)
                    }

                    item {
                        FinancialRelationshipSummary(
                            totalValue = state.entity.totalBusinessValue,
                            receivable = state.totalReceivable,
                            payable = state.totalPayable
                        )
                    }

                    item {
                        MemberAnalyticsSection(state.analytics)
                    }

                    item {
                        ContactActions(state.entity)
                    }

                    if (!state.entity.companyName.isNullOrBlank() || !state.entity.jobTitle.isNullOrBlank() || state.entity.address.isNotBlank()) {
                        item {
                            BusinessInfoSection(state.entity)
                        }
                    }

                    if (state.entity.notes.isNotBlank()) {
                        item {
                            NotesSection(state.entity.notes)
                        }
                    }

                    if (state.dues.isNotEmpty()) {
                        item {
                            Text(
                                "Recent Activity",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = spacing.xxl)
                            )
                        }

                        items(state.dues) { due ->
                            ActivityHistoryItem(due, onNavigateToDueDetails)
                        }
                    }
                }
            }
            is MemberDetailsUiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.message, color = colors.error)
                }
            }
        }
    }
}

@Composable
private fun MemberProfileHeader(entity: NetworkEntity) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        listOf(colors.primary.copy(alpha = 0.2f), colors.card)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                entity.name.take(1).uppercase(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
        }

        Spacer(Modifier.height(spacing.lg))

        Text(
            entity.name,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier.padding(top = spacing.xs)
        ) {
            Surface(
                color = colors.primary.copy(alpha = 0.1f),
                shape = CircleShape,
                border = BorderStroke(0.5.dp, colors.primary.copy(alpha = 0.2f))
            ) {
                Text(
                    entity.relationshipType,
                    modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "•",
                color = colors.border
            )
            Text(
                entity.phone,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun FinancialRelationshipSummary(totalValue: Double, receivable: Double, payable: Double) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xxl),
        shape = RoundedCornerShape(radius.xl),
        color = colors.background,
    ) {
        Column(Modifier.padding(spacing.screenPadding)) {
            Text("Business Relationship", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            Spacer(Modifier.height(spacing.lg))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SummaryItem("Receivable", "৳%,.0f".format(receivable), colors.success)
                SummaryItem("Payable", "৳%,.0f".format(payable), colors.error)
                SummaryItem("Total Value", "৳%,.0f".format(totalValue), colors.textPrimary)
            }
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String, color: Color) {
    val colors = NexTheme.colors
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ContactActions(entity: NetworkEntity) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xxl),
        horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)
    ) {
        if (entity.phone.isNotBlank()) {
            ActionButton(Icons.Rounded.Call, "Call", colors.primary, Modifier.weight(1f)) {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${entity.phone}"))
                context.startActivity(intent)
            }
        }
        
        val whatsappNumber = entity.whatsapp ?: entity.phone
        if (whatsappNumber.isNotBlank()) {
            ActionButton(Icons.AutoMirrored.Rounded.Message, "WhatsApp", colors.success, Modifier.weight(1f)) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$whatsappNumber"))
                context.startActivity(intent)
            }
        }

        if (!entity.email.isNullOrBlank()) {
            ActionButton(Icons.Rounded.Email, "Email", colors.warning, Modifier.weight(1f)) {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${entity.email}"))
                context.startActivity(intent)
            }
        }
    }
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(radius.lg),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.15f))
    ) {
        Column(
            Modifier.padding(vertical = spacing.itemGap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(spacing.xl))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun BusinessInfoSection(entity: NetworkEntity) {
    CrmDetailSection(title = "Business Details", icon = Icons.Rounded.Business) {
        Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)) {
            if (!entity.companyName.isNullOrBlank()) {
                DetailRow("Company", entity.companyName!!)
            }
            if (!entity.jobTitle.isNullOrBlank()) {
                DetailRow("Job Title", entity.jobTitle!!)
            }
            if (entity.address.isNotBlank()) {
                DetailRow("Address", entity.address)
            }
        }
    }
}

@Composable
private fun NotesSection(notes: String) {
    val colors = NexTheme.colors
    CrmDetailSection(title = "Notes & Reminders", icon = Icons.AutoMirrored.Rounded.Notes) {
        Text(
            text = notes,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CrmDetailSection(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(
        modifier = Modifier.padding(horizontal = spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Icon(icon, null, tint = colors.primary, modifier = Modifier.size(spacing.lg))
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, fontWeight = FontWeight.Bold)
        }
        Surface(
            color = colors.background.copy(alpha = 0.5f),
            shape = RoundedCornerShape(radius.lg),
            border = BorderStroke(1.dp, colors.card)
        ) {
            Box(Modifier.padding(spacing.lg)) {
                content()
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val colors = NexTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ActivityHistoryItem(due: Due, onNavigateToDueDetails: (Long) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xxl, vertical = spacing.xs)
            .clickable { onNavigateToDueDetails(due.id) },
        shape = RoundedCornerShape(radius.lg),
        color = colors.background.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.padding(spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val color = if (due.type == DueType.Receivable) colors.success else colors.error
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Spacer(Modifier.width(spacing.lg))
            Column(Modifier.weight(1f)) {
                Text(due.notes.ifBlank { "Due Payment" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Text(
                    SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(due.dueDate)),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
            Text(
                "${if (due.type == DueType.Receivable) "+" else "-"}৳%,.0f".format(due.totalAmount),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

@Composable
private fun MemberAnalyticsSection(analytics: MemberAnalytics) {
    val spacing = NexTheme.spacing
    val dateFormat = remember { SimpleDateFormat("MMM yyyy", Locale.getDefault()) }
    val fullDateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    CrmDetailSection(title = "Analytics & Insights", icon = Icons.Rounded.Analytics) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            DetailRow("Member Since", dateFormat.format(Date(analytics.memberSince)))
            DetailRow("Total Transactions", "${analytics.totalTransactions}")
            DetailRow("Total Income", "৳%,.0f".format(analytics.totalIncome))
            DetailRow("Projects", "${analytics.completedProjects}/${analytics.totalProjects} completed")
            DetailRow("Avg Project Value", "৳%,.0f".format(analytics.avgProjectValue))
            DetailRow("Monthly Avg Income", "৳%,.0f".format(analytics.monthlyAvgIncome))
            DetailRow("Payment Reliability", "${(analytics.paymentReliabilityScore * 100).toInt()}%")
            DetailRow("Due Record", "${analytics.onTimeDuePayments} on-time, ${analytics.lateDuePayments} late")
            if (analytics.lastActivityDate > 0) {
                DetailRow("Last Activity", fullDateFormat.format(Date(analytics.lastActivityDate)))
            }
            if (analytics.topCategories.isNotEmpty()) {
                DetailRow("Top Category", analytics.topCategories.first().first)
            }
        }
    }
}

@Composable
private fun LoadingState(padding: PaddingValues) {
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(spacing.xl)
    ) {
        SkeletonLoader(Modifier.size(90.dp).clip(CircleShape).align(Alignment.CenterHorizontally))
        SkeletonLoader(Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(radius.xl)))
        SkeletonLoader(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(radius.lg)))
    }
}
