package com.nazrul.nextrack.features.network

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
                            tint = colors.textPrimary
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
                                tint = colors.primary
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
                        color = colors.error
                    )
                }
            }

            is MemberDetailsUiState.Success -> {

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(
                        start = spacing.xl,
                        end = spacing.xl,
                        top = spacing.lg,
                        bottom = spacing.xxxl
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.xl)
                ) {

                    item {
                        HeroProfileCard(
                            entity = state.entity,
                            analytics = state.analytics
                        )
                    }

                    item {
                        QuickActionRow(state.entity)
                    }

                    item {
                        FinancialOverviewSection(
                            totalValue = state.entity.totalBusinessValue,
                            receivable = state.totalReceivable,
                            payable = state.totalPayable
                        )
                    }

                    item {
                        InsightCard(state.analytics)
                    }

                    item {
                        AnalyticsGrid(state.analytics)
                    }

                    if (
                        !state.entity.companyName.isNullOrBlank() ||
                        !state.entity.jobTitle.isNullOrBlank() ||
                        state.entity.address.isNotBlank()
                    ) {
                        item {
                            BusinessInfoCard(state.entity)
                        }
                    }

                    if (state.entity.notes.isNotBlank()) {
                        item {
                            NotesCard(state.entity.notes)
                        }
                    }

                    if (state.dues.isNotEmpty()) {

                        item {
                            SectionTitle(
                                title = "Activity Timeline",
                                icon = Icons.Rounded.Timeline
                            )
                        }

                        items(state.dues) { due ->
                            ActivityTimelineItem(
                                due = due,
                                onNavigateToDueDetails = onNavigateToDueDetails
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroProfileCard(
    entity: NetworkEntity,
    analytics: MemberAnalytics
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius.xxl),
        color = colors.card,
        tonalElevation = 2.dp,
        border = BorderStroke(
            1.dp,
            colors.border.copy(alpha = 0.35f)
        )
    ) {

        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.primary.copy(alpha = 0.18f),
                            colors.card
                        )
                    )
                )
                .padding(spacing.xl)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.15f))
                        .border(
                            1.5.dp,
                            colors.primary.copy(alpha = 0.25f),
                            CircleShape
                        ),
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

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = entity.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        shape = CircleShape,
                        color = colors.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = entity.relationshipType,
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 5.dp
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    colors.success,
                                    CircleShape
                                )
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = entity.phone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.xl))

            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {

                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Value",
                    value = "৳%,.0f".format(entity.totalBusinessValue),
                    color = colors.primary
                )

                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Projects",
                    value = "${analytics.completedProjects}",
                    color = colors.success
                )

                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Reliability",
                    value = "${(analytics.paymentReliabilityScore * 100).toInt()}%",
                    color = colors.warning
                )
            }
        }
    }
}

@Composable
private fun MiniStatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    color: Color
) {

    val colors = NexTheme.colors

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = colors.background.copy(alpha = 0.7f)
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun QuickActionRow(entity: NetworkEntity) {

    val colors = NexTheme.colors
    val context = LocalContext.current

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        if (entity.phone.isNotBlank()) {

            item {

                ActionPill(
                    icon = Icons.Rounded.Call,
                    text = "Call",
                    color = colors.primary
                ) {

                    context.startActivity(
                        Intent(
                            Intent.ACTION_DIAL,
                            Uri.parse("tel:${entity.phone}")
                        )
                    )
                }
            }
        }

        val whatsapp = entity.whatsapp ?: entity.phone

        if (whatsapp.isNotBlank()) {

            item {

                ActionPill(
                    icon = Icons.AutoMirrored.Rounded.Message,
                    text = "WhatsApp",
                    color = colors.success
                ) {

                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://wa.me/$whatsapp")
                        )
                    )
                }
            }
        }

        if (!entity.email.isNullOrBlank()) {

            item {

                ActionPill(
                    icon = Icons.Rounded.Email,
                    text = "Email",
                    color = colors.warning
                ) {

                    context.startActivity(
                        Intent(
                            Intent.ACTION_SENDTO,
                            Uri.parse("mailto:${entity.email}")
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    text: String,
    color: Color,
    onClick: () -> Unit
) {

    val colors = NexTheme.colors

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.card,
        border = BorderStroke(
            1.dp,
            color.copy(alpha = 0.18f)
        )
    ) {

        Row(
            modifier = Modifier.padding(
                horizontal = 18.dp,
                vertical = 14.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun FinancialOverviewSection(
    totalValue: Double,
    receivable: Double,
    payable: Double
) {

    val colors = NexTheme.colors

    Column {

        SectionTitle(
            title = "Overview",
            icon = Icons.Rounded.AccountBalanceWallet
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            item {
                FinanceCard(
                    title = "Receivable",
                    amount = receivable,
                    color = colors.success,
                    icon = Icons.Rounded.SouthWest
                )
            }

            item {
                FinanceCard(
                    title = "Payable",
                    amount = payable,
                    color = colors.error,
                    icon = Icons.Rounded.NorthEast
                )
            }

            item {
                FinanceCard(
                    title = "Total Value",
                    amount = totalValue,
                    color = colors.primary,
                    icon = Icons.Rounded.PieChart
                )
            }
        }
    }
}

@Composable
private fun FinanceCard(
    title: String,
    amount: Double,
    color: Color,
    icon: ImageVector
) {

    val colors = NexTheme.colors

    Surface(
        modifier = Modifier.width(200.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.card,
        border = BorderStroke(
            1.dp,
            color.copy(alpha = 0.14f)
        )
    ) {

        Column(
            modifier = Modifier.padding(20.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color.copy(alpha = 0.12f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    icon,
                    contentDescription = null,
                    tint = color
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "৳%,.0f".format(amount),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun InsightCard(analytics: MemberAnalytics) {

    val colors = NexTheme.colors

    val score = (analytics.paymentReliabilityScore * 100).toInt()

    val insight = when {
        score >= 80 -> "Excellent payment reliability and healthy business relationship."
        score >= 60 -> "Good relationship with stable transaction history."
        else -> "Payment consistency needs monitoring."
    }

    val color = when {
        score >= 80 -> colors.success
        score >= 60 -> colors.warning
        else -> colors.error
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(
            1.dp,
            color.copy(alpha = 0.15f)
        )
    ) {

        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color.copy(alpha = 0.15f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = color
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {

                Text(
                    text = "Relationship Insight",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = insight,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun AnalyticsGrid(analytics: MemberAnalytics) {

    val dateFormat = remember {
        SimpleDateFormat("MMM yyyy", Locale.getDefault())
    }

    Column {

        SectionTitle(
            title = "Insights",
            icon = Icons.Rounded.Analytics
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.height(340.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            userScrollEnabled = false
        ) {

            item {
                AnalyticsCard(
                    title = "Transactions",
                    value = analytics.totalTransactions.toString(),
                    icon = Icons.Rounded.ReceiptLong
                )
            }

            item {
                AnalyticsCard(
                    title = "Monthly Avg",
                    value = "৳%,.0f".format(analytics.monthlyAvgIncome),
                    icon = Icons.Rounded.BarChart
                )
            }

            item {
                AnalyticsCard(
                    title = "Avg Project",
                    value = "৳%,.0f".format(analytics.avgProjectValue),
                    icon = Icons.Rounded.Workspaces
                )
            }

            item {
                AnalyticsCard(
                    title = "Member Since",
                    value = dateFormat.format(Date(analytics.memberSince)),
                    icon = Icons.Rounded.Schedule
                )
            }
        }
    }
}

@Composable
private fun AnalyticsCard(
    title: String,
    value: String,
    icon: ImageVector
) {

    val colors = NexTheme.colors

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        tonalElevation = 2.dp
    ) {

        Column(
            modifier = Modifier.padding(18.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        colors.primary.copy(alpha = 0.1f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    icon,
                    contentDescription = null,
                    tint = colors.primary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun BusinessInfoCard(entity: NetworkEntity) {

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = NexTheme.colors.card
    ) {

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            SectionTitle(
                title = "Business",
                icon = Icons.Rounded.Business
            )

            entity.companyName?.let {
                InfoItem(Icons.Rounded.BusinessCenter, it)
            }

            entity.jobTitle?.let {
                InfoItem(Icons.Rounded.Work, it)
            }

            if (entity.address.isNotBlank()) {
                InfoItem(Icons.Rounded.LocationOn, entity.address)
            }
        }
    }
}

@Composable
private fun InfoItem(
    icon: ImageVector,
    text: String
) {

    val colors = NexTheme.colors

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun NotesCard(notes: String) {

    val colors = NexTheme.colors

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.warning.copy(alpha = 0.05f)
    ) {

        Column(
            modifier = Modifier.padding(20.dp)
        ) {

            SectionTitle(
                title = "Notes",
                icon = Icons.AutoMirrored.Rounded.Notes
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = notes,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun ActivityTimelineItem(
    due: Due,
    onNavigateToDueDetails: (Long) -> Unit
) {

    val colors = NexTheme.colors

    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }

    val amountColor =
        if (due.type == DueType.Receivable)
            colors.success
        else
            colors.error

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onNavigateToDueDetails(due.id)
            },
        shape = RoundedCornerShape(22.dp),
        color = colors.card
    ) {

        Row(
            modifier = Modifier.padding(18.dp)
        ) {

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(
                            amountColor,
                            CircleShape
                        )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(60.dp)
                        .background(
                            colors.border
                        )
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = due.notes.ifBlank { "Transaction" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = dateFormat.format(Date(due.dueDate)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            }

            Text(
                text = "${if (due.type == DueType.Receivable) "+" else "-"}৳%,.0f"
                    .format(due.totalAmount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    icon: ImageVector
) {

    val colors = NexTheme.colors

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun RedesignedLoadingState(
    padding: PaddingValues
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(28.dp))
        )

        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(50.dp))
        )

        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(24.dp))
        )

        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(24.dp))
        )
    }
}