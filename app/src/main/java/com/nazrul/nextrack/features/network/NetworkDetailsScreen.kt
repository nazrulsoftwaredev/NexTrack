package com.nazrul.nextrack.features.network

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.MemberAnalytics
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.AppChip
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.util.rememberHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.nazrul.nextrack.core.ui.components.items.TimelineItem as SharedTimelineItem

@Composable
fun NetworkDetailsScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onNavigateToDueDetails: (Long) -> Unit = {},
    onNavigateToWorkDetails: (Long) -> Unit = {},
    viewModel: NetworkDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NexTheme.colors

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Contact Details",
                subtitle = "Relationship overview",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = colors.textPrimary
                        )
                    }
                },
                actions = {
                    if (uiState is NetworkDetailsUiState.Success) {
                        val entity = (uiState as NetworkDetailsUiState.Success).entity

                        FilledTonalIconButton(
                            onClick = { onEdit(entity.id) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.primary.copy(alpha = 0.12f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = colors.primary
                            )
                        }
                    }
                })
        }) { padding ->

        when (val state = uiState) {

            is NetworkDetailsUiState.Loading -> {
                LoadingState(padding)
            }

            is NetworkDetailsUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        color = colors.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            is NetworkDetailsUiState.Success -> {
                SuccessContent(
                    state = state,
                    padding = padding,
                    onNavigateToDueDetails = onNavigateToDueDetails,
                    onNavigateToWorkDetails = onNavigateToWorkDetails
                )
            }
        }
    }
}

@Composable
private fun SuccessContent(
    state: NetworkDetailsUiState.Success,
    padding: PaddingValues,
    onNavigateToDueDetails: (Long) -> Unit,
    onNavigateToWorkDetails: (Long) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    var selectedSectionTab by remember { mutableStateOf(0) } // 0 = Activities, 1 = Transactions

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding), contentPadding = PaddingValues(
            vertical = spacing.lg
        ), verticalArrangement = Arrangement.spacedBy(spacing.lg)
    ) {

        item {
            FlippableProfileCard(
                entity = state.entity, modifier = Modifier.padding(horizontal = spacing.xl)
            )
        }

        // Tags Row
        if (state.entity.tags.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xl),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tags",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(spacing.xs))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(state.entity.tags) { tag ->
                            AppChip(
                                label = tag,
                                selected = false,
                                onClick = {}
                            )
                        }
                    }
                }
            }
        }

        item {
            QuickActionsSection(state.entity)
        }

        // Relationship Intelligence & Health Section
        item {
            RelationshipIntelligenceCard(
                entity = state.entity,
                modifier = Modifier.padding(horizontal = spacing.xl)
            )
        }

        // Project Status Card
        item {
            ProjectIntelligenceCard(
                entity = state.entity,
                activities = state.activities,
                modifier = Modifier.padding(horizontal = spacing.xl)
            )
        }

        // Financial Terms & Settings Card
        item {
            FinancialTermsCard(
                entity = state.entity,
                modifier = Modifier.padding(horizontal = spacing.xl)
            )
        }

        item {
            FinanceOverview(
                receivable = state.totalReceivable,
                payable = state.totalPayable,
                totalValue = state.entity.totalBusinessValue,
                modifier = Modifier.padding(horizontal = spacing.xl)
            )
        }

        item {
            AnalyticsSection(
                analytics = state.analytics, modifier = Modifier.padding(horizontal = spacing.xl)
            )
        }

        if (state.entity.notes.isNotBlank()) {
            item {
                NotesSection(
                    notes = state.entity.notes, modifier = Modifier.padding(horizontal = spacing.xl)
                )
            }
        }

        // Dynamic Tab Selector for Activities vs Transactions
        item {
            Row(
                modifier = Modifier.padding(horizontal = spacing.xl, vertical = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                val tabBg0 = if (selectedSectionTab == 0) colors.primary else colors.surface
                val tabText0 = if (selectedSectionTab == 0) colors.textOnPrimary else colors.textPrimary
                val border0 = if (selectedSectionTab == 0) Color.Transparent else colors.borderSubtle
                
                Surface(
                    modifier = Modifier.weight(1f),
                    onClick = { selectedSectionTab = 0 },
                    shape = RoundedCornerShape(12.dp),
                    color = tabBg0,
                    border = BorderStroke(1.dp, border0),
                    tonalElevation = if (selectedSectionTab == 0) 4.dp else 1.dp
                ) {
                    Text(
                        text = "Activities (${state.activities.size})",
                        modifier = Modifier.padding(vertical = 12.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tabText0
                    )
                }
                
                val tabBg1 = if (selectedSectionTab == 1) colors.primary else colors.surface
                val tabText1 = if (selectedSectionTab == 1) colors.textOnPrimary else colors.textPrimary
                val border1 = if (selectedSectionTab == 1) Color.Transparent else colors.borderSubtle
                
                Surface(
                    modifier = Modifier.weight(1f),
                    onClick = { selectedSectionTab = 1 },
                    shape = RoundedCornerShape(12.dp),
                    color = tabBg1,
                    border = BorderStroke(1.dp, border1),
                    tonalElevation = if (selectedSectionTab == 1) 4.dp else 1.dp
                ) {
                    Text(
                        text = "Transactions (${state.transactions.size})",
                        modifier = Modifier.padding(vertical = 12.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tabText1
                    )
                }
            }
        }

        // Display list content depending on active tab selection
        if (selectedSectionTab == 0) {
            if (state.activities.isEmpty()) {
                item {
                    Text(
                        text = "No activities or dues found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = spacing.xl)
                    )
                }
            } else {
                items(state.activities) { activity ->
                    when (activity) {
                        is MemberActivity.Debt -> {
                            ActivityTimelineItem(
                                due = activity.due,
                                onNavigateToDueDetails = onNavigateToDueDetails,
                                modifier = Modifier.padding(horizontal = spacing.xl)
                            )
                        }
                        is MemberActivity.Project -> {
                            ProjectTimelineItem(
                                workLog = activity.workLog,
                                onNavigateToWorkDetails = onNavigateToWorkDetails,
                                modifier = Modifier.padding(horizontal = spacing.xl)
                            )
                        }
                    }
                }
            }
        } else {
            if (state.transactions.isEmpty()) {
                item {
                    Text(
                        text = "No transactions recorded for this contact.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = spacing.xl)
                    )
                }
            } else {
                items(state.transactions) { transaction ->
                    TransactionTimelineItem(
                        transaction = transaction,
                        modifier = Modifier.padding(horizontal = spacing.xl)
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun FlippableProfileCard(
    entity: NetworkEntity,
    modifier: Modifier = Modifier
) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    val haptic = rememberHaptic()

    val isFlippable = entity.companyName != null || entity.address.isNotBlank() || entity.jobTitle != null

    if (!isFlippable) {
        ProfileHeroSection(entity = entity, modifier = modifier)
        return
    }

    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "cardFlip"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { 
                flipped = !flipped 
                haptic.tick()
            }
    ) {
        if (rotation <= 90f) {
            Box(Modifier.fillMaxSize()) {
                ProfileHeroSection(
                    entity = entity,
                    modifier = Modifier.fillMaxSize()
                )

                // Flip Hint
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(spacing.lg),
                    shape = CircleShape,
                    color = colors.primary.copy(alpha = 0.1f),
                    onClick = { 
                        flipped = !flipped 
                        haptic.tick()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "Flip Card",
                        tint = colors.primary,
                        modifier = Modifier
                            .padding(4.dp)
                            .size(16.dp)
                    )
                }
            }
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = 180f
                    }
            ) {
                BusinessInfoCard(
                    entity = entity,
                    modifier = Modifier.fillMaxSize()
                )

                // Back Hint
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(spacing.lg),
                    shape = CircleShape,
                    color = colors.primary.copy(alpha = 0.1f),
                    onClick = { 
                        flipped = !flipped 
                        haptic.tick()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "Flip Card",
                        tint = colors.primary,
                        modifier = Modifier
                            .padding(4.dp)
                            .size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileHeroSection(
    entity: NetworkEntity, modifier: Modifier = Modifier
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(radius.xl),
        color = colors.surface,
        tonalElevation = 2.dp,
        shadowElevation = 0.dp
    ) {

        Box {

            // Decorative circles (Subtle & Dynamic)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 30.dp, y = (-20).dp)
                    .size(140.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                colors.primary.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        ), CircleShape
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-10).dp, y = 10.dp)
                    .size(80.dp)
                    .background(
                        colors.accent.copy(alpha = 0.04f), CircleShape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(spacing.xxl)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    // Avatar
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        colors.primary.copy(alpha = 0.2f),
                                        colors.accent.copy(alpha = 0.15f)
                                    )
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                color = colors.primary.copy(alpha = 0.2f),
                                shape = CircleShape
                            ), contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = entity.name.trim().take(1).uppercase(),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.primary
                        )
                    }

                    Spacer(modifier = Modifier.width(spacing.xl))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        // Name
                        Text(
                            text = entity.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(spacing.xs))

                        // Phone
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )

                            Spacer(modifier = Modifier.width(spacing.sm))

                            Text(
                                text = entity.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Email
                        if (entity.email?.isNotBlank() ?: false) {

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )

                                Spacer(modifier = Modifier.width(spacing.sm))

                                entity.email?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bottom Info Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    AppChip(
                        label = entity.relationshipType,
                        selected = true,
                        onClick = {},
                        selectedColor = colors.primary
                    )

                    Surface(
                        shape = RoundedCornerShape(radius.pill),
                        color = colors.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(0.5.dp, colors.borderSubtle)
                    ) {

                        Row(
                            modifier = Modifier.padding(
                                horizontal = spacing.md, vertical = spacing.xs
                            ), verticalAlignment = Alignment.CenterVertically
                        ) {

                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                text = "Network Contact",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsSection(entity: NetworkEntity) {
 
    val context = LocalContext.current
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
 
    val showSocials = !entity.facebookPage.isNullOrBlank() || !entity.website.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
 
            if (entity.phone.isNotBlank()) {
                ActionCard(
                    icon = Icons.Rounded.Call,
                    title = "Call",
                    color = colors.primary,
                    modifier = Modifier.weight(1f)
                ) {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_DIAL, Uri.parse("tel:${entity.phone}")
                        )
                    )
                }
            }
 
            val whatsapp = entity.whatsapp ?: entity.phone
 
            if (whatsapp.isNotBlank()) {
                ActionCard(
                    icon = Icons.AutoMirrored.Rounded.Message,
                    title = "WhatsApp",
                    color = colors.success,
                    modifier = Modifier.weight(1f)
                ) {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW, Uri.parse("https://wa.me/$whatsapp")
                        )
                    )
                }
            }
 
            if (!entity.email.isNullOrBlank()) {
                ActionCard(
                    icon = Icons.Rounded.Email,
                    title = "Email",
                    color = colors.warning,
                    modifier = Modifier.weight(1f)
                ) {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_SENDTO, Uri.parse("mailto:${entity.email}")
                        )
                    )
                }
            }
        }

        if (showSocials) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                if (!entity.facebookPage.isNullOrBlank()) {
                    ActionCard(
                        icon = Icons.Rounded.Person,
                        title = "Facebook",
                        color = colors.primary,
                        modifier = Modifier.weight(1f)
                    ) {
                        val fbUrl = entity.facebookPage.orEmpty()
                        val intentUrl = if (fbUrl.startsWith("http")) fbUrl else "https://facebook.com/$fbUrl"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(intentUrl)))
                    }
                }
                if (!entity.website.isNullOrBlank()) {
                    ActionCard(
                        icon = Icons.Rounded.Business,
                        title = "Website",
                        color = colors.accent,
                        modifier = Modifier.weight(1f)
                    ) {
                        val webUrl = entity.website.orEmpty()
                        val intentUrl = if (webUrl.startsWith("http")) webUrl else "https://$webUrl"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(intentUrl)))
                    }
                }
                val singleSocial = entity.facebookPage.isNullOrBlank() || entity.website.isNullOrBlank()
                if (singleSocial) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ActionCard(
    icon: ImageVector,
    title: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = colors.card,
        modifier = modifier,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(25.dp)
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FinanceOverview(
    receivable: Double, payable: Double, totalValue: Double, modifier: Modifier = Modifier
) {

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Column(
        modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {

        SectionTitle(
            title = "Financial Overview",
            icon = Icons.Rounded.AccountBalanceWallet,
            modifier = Modifier.padding(horizontal = spacing.sm)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {

            ModernStatCard(
                title = "Receivable",
                value = "৳%,.0f".format(receivable),
                icon = Icons.Rounded.SouthWest,
                color = colors.success,
                modifier = Modifier.weight(1f)
            )

            ModernStatCard(
                title = "Payable",
                value = "৳%,.0f".format(payable),
                icon = Icons.Rounded.NorthEast,
                color = colors.error,
                modifier = Modifier.weight(1f)
            )
        }

        ModernStatCard(
            title = "Business Value",
            value = "৳%,.0f".format(totalValue),
            icon = Icons.Rounded.PieChart,
            color = colors.primary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AnalyticsSection(
    analytics: MemberAnalytics, modifier: Modifier = Modifier
) {

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    val dateFormat = remember {
        SimpleDateFormat("MMM yyyy", Locale.getDefault())
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {

            ModernStatCard(
                title = "Reliability",
                value = "${(analytics.paymentReliabilityScore * 100).toInt()}%",
                icon = Icons.Rounded.Verified,
                color = colors.accent,
                modifier = Modifier.weight(1f)
            )

            ModernStatCard(
                title = "Transactions",
                value = analytics.totalTransactions.toString(),
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                color = colors.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {

            ModernStatCard(
                title = "Member Since",
                value = dateFormat.format(Date(analytics.memberSince)),
                icon = Icons.Rounded.Event,
                color = colors.warning,
                modifier = Modifier.weight(1f)
            )

            ModernStatCard(
                title = "Avg Project",
                value = "৳%,.0f".format(analytics.avgProjectValue),
                icon = Icons.Rounded.Work,
                color = colors.success,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModernStatCard(
    title: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier
) {

    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val colors = NexTheme.colors

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(radius.lg),
        color = colors.surface,
        tonalElevation = 1.dp
    ) {

        Column(
            modifier = Modifier.padding(spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.10f)), contentAlignment = Alignment.Center
            ) {

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(spacing.sm))

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(spacing.xs))

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BusinessInfoCard(
    entity: NetworkEntity, modifier: Modifier = Modifier
) {

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    val radius = NexTheme.radius

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(radius.xl),
        color = colors.surfaceSecondary,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.5f))
    ) {

        Box {
            // Decorative elements (Accent colored for distinction)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-20).dp, y = 20.dp)
                    .size(120.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                colors.accent.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        ), CircleShape
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 10.dp, y = (-10).dp)
                    .size(60.dp)
                    .background(
                        colors.primary.copy(alpha = 0.04f), CircleShape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(spacing.xxl)
            ) {

                SectionTitle(
                    title = "Business Information",
                    icon = Icons.Rounded.Business,
                    modifier = Modifier.padding(horizontal = spacing.none)
                )

                Spacer(modifier = Modifier.height(spacing.xl))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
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
                
                // Subtle business card tag
                Text(
                    text = "PROFESSIONAL PROFILE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent.copy(alpha = 0.6f),
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun NotesSection(
    notes: String, modifier: Modifier = Modifier
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius.lg),
        color = colors.surface,
        tonalElevation = 1.dp
    ) {

        Column(modifier = Modifier.padding(spacing.lg)) {

            SectionTitle(
                title = "Notes",
                icon = Icons.AutoMirrored.Rounded.Notes,
                modifier = Modifier.padding(horizontal = spacing.none)
            )

            Spacer(modifier = Modifier.height(spacing.md))

            Text(
                text = notes,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector, text: String
) {

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Row(
        modifier = Modifier.padding(vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.08f)), contentAlignment = Alignment.Center
        ) {

            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(spacing.md))

        Text(
            text = text, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary
        )
    }
}

@Composable
private fun ActivityTimelineItem(
    due: Due, onNavigateToDueDetails: (Long) -> Unit, modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val isReceivable = due.type == DueType.Receivable
    val accent = if (isReceivable) colors.success else colors.error

    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }

    SharedTimelineItem(
        title = due.notes.ifBlank { "Transaction Activity" },
        subtitle = dateFormat.format(Date(due.dueDate)),
        icon = if (isReceivable) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
        accentColor = accent,
        amount = "${if (isReceivable) "+" else "-"}৳%,.0f".format(due.totalAmount),
        onClick = { onNavigateToDueDetails(due.id) },
        modifier = modifier
    )
}

@Composable
private fun TransactionTimelineItem(
    transaction: Transaction,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val isIncome = transaction.type == "Income"
    val accent = if (isIncome) colors.success else colors.error

    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }

    val displayTitle = transaction.note.ifBlank { transaction.category }

    SharedTimelineItem(
        title = displayTitle,
        subtitle = dateFormat.format(Date(transaction.date)),
        icon = if (isIncome) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
        accentColor = accent,
        amount = "${if (isIncome) "+" else "-"}৳%,.0f".format(transaction.amount),
        onClick = {},
        modifier = modifier
    )
}

@Composable
private fun RelationshipIntelligenceCard(
    entity: NetworkEntity,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius.lg),
        color = colors.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            SectionTitle(
                title = "Relationship Intelligence",
                icon = Icons.Rounded.Verified,
                modifier = Modifier.padding(horizontal = spacing.none)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    RelationshipMetric(
                        label = "Trust Score",
                        value = "${(entity.trustScore * 100).toInt()}%",
                        progress = entity.trustScore
                    )
                    Spacer(modifier = Modifier.height(spacing.sm))
                    RelationshipMetric(
                        label = "Response Rate",
                        value = "${(entity.responseRate * 100).toInt()}%",
                        progress = entity.responseRate
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    RelationshipMetric(
                        label = "Payment Speed",
                        value = "${(entity.paymentSpeedScore * 100).toInt()}%",
                        progress = entity.paymentSpeedScore
                    )
                    Spacer(modifier = Modifier.height(spacing.sm))
                    RelationshipMetric(
                        label = "Strength",
                        value = "${(entity.relationshipStrength * 100).toInt()}%",
                        progress = entity.relationshipStrength
                    )
                }
            }

            HorizontalDivider(
                color = colors.divider.copy(alpha = 0.5f),
                thickness = 1.dp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Total Interactions:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                }
                Text(
                    text = "${entity.interactionCount}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            entity.lastContactDate?.let { lastContact ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Event,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Last Contacted:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                    Text(
                        text = dateFormat.format(Date(lastContact)),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun RelationshipMetric(
    label: String,
    value: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors

    val safeProgress = progress.coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { safeProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = colors.primary,
            trackColor = colors.borderSubtle
        )
    }
}

@Composable
private fun ProjectIntelligenceCard(
    entity: NetworkEntity,
    activities: List<MemberActivity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }

    val workLogs = remember(activities) {
        activities.filterIsInstance<MemberActivity.Project>().map { it.workLog }
    }

    val hasProjects = workLogs.isNotEmpty()
    val showCard = hasProjects ||
                   entity.currentProject != null || 
                   entity.projectType != null || 
                   entity.serviceNeeded != null || 
                   entity.equipmentInstalled != null || 
                   entity.eventDate != null

    if (!showCard) return

    val activeProjects = workLogs.filter { it.status != "Completed" && it.status != "Cancelled" }
    val completedProjects = workLogs.filter { it.status == "Completed" }
    val totalProjectValue = workLogs.sumOf { it.income }
    val totalPaidAmount = workLogs.sumOf { it.paidAmount }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius.lg),
        color = colors.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            SectionTitle(
                title = "Project & Service Status",
                icon = Icons.Rounded.Work,
                modifier = Modifier.padding(horizontal = spacing.none)
            )

            // Project Stats Row
            if (hasProjects) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    ProjectStatChip(
                        label = "Total",
                        value = "${workLogs.size}",
                        color = colors.primary,
                        modifier = Modifier.weight(1f)
                    )
                    ProjectStatChip(
                        label = "Active",
                        value = "${activeProjects.size}",
                        color = colors.warning,
                        modifier = Modifier.weight(1f)
                    )
                    ProjectStatChip(
                        label = "Done",
                        value = "${completedProjects.size}",
                        color = colors.success,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Payment progress for all projects combined
                if (totalProjectValue > 0) {
                    val paymentProgress = (totalPaidAmount / totalProjectValue).toFloat().coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Payment Progress",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            Text(
                                text = "৳%,.0f / ৳%,.0f".format(totalPaidAmount, totalProjectValue),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { paymentProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (paymentProgress >= 1f) colors.success else colors.primary,
                            trackColor = colors.borderSubtle
                        )
                    }
                }

                HorizontalDivider(
                    color = colors.divider.copy(alpha = 0.5f),
                    thickness = 1.dp
                )

                // Show each project as a mini row
                val sortedProjects = (activeProjects + completedProjects).take(5)
                sortedProjects.forEach { log ->
                    ProjectWorkLogRow(
                        workLog = log,
                        dateFormat = dateFormat
                    )
                }
                if (workLogs.size > 5) {
                    Text(
                        text = "+${workLogs.size - 5} more projects",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Fallback to entity-level fields if no workLogs
            if (!hasProjects) {
                entity.currentProject?.let {
                    ProjectInfoRow(label = "Current Project", value = it)
                }
                entity.projectType?.let {
                    ProjectInfoRow(label = "Project Type", value = it)
                }
            }
            entity.serviceNeeded?.let {
                ProjectInfoRow(label = "Service Needed", value = it)
            }
            entity.equipmentInstalled?.let {
                ProjectInfoRow(label = "Equipment Installed", value = it)
            }
            entity.eventDate?.let {
                ProjectInfoRow(label = "Important Date", value = dateFormat.format(Date(it)))
            }
        }
    }
}

@Composable
private fun ProjectStatChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.08f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun ProjectWorkLogRow(
    workLog: WorkLog,
    dateFormat: SimpleDateFormat
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val statusColor = when (workLog.status) {
        "Completed" -> colors.success
        "In Progress" -> colors.warning
        "Cancelled" -> colors.error
        else -> colors.primary
    }

    val displayTitle = remember(workLog.title, workLog.location) {
        if (workLog.location.isNotBlank()) {
            "${workLog.title} — ${workLog.location}"
        } else {
            workLog.title
        }
    }

    val subtitle = remember(workLog, dateFormat) {
        val parts = mutableListOf<String>()
        parts.add("#${workLog.id}")
        if (workLog.category.isNotBlank() && !workLog.category.equals(workLog.title, ignoreCase = true)) {
            parts.add(workLog.category)
        }
        parts.add(dateFormat.format(Date(workLog.date)))
        parts.joinToString(" • ")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(statusColor)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = statusColor.copy(alpha = 0.12f)
        ) {
            Text(
                text = workLog.status,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = statusColor
            )
        }
    }
}

@Composable
private fun ProjectInfoRow(
    label: String,
    value: String
) {
    val colors = NexTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun FinancialTermsCard(
    entity: NetworkEntity,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val showCard = entity.creditLimit != null || 
                   entity.defaultPaymentMethod != null || 
                   entity.budget != null || 
                   entity.paymentStatus != null

    if (!showCard) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius.lg),
        color = colors.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            SectionTitle(
                title = "Financial Terms & Settings",
                icon = Icons.Rounded.AccountBalanceWallet,
                modifier = Modifier.padding(horizontal = spacing.none)
            )

            entity.creditLimit?.let {
                ProjectInfoRow(label = "Credit Limit", value = "৳%,.0f".format(it))
            }
            entity.budget?.let {
                ProjectInfoRow(label = "Allocated Budget", value = "৳%,.0f".format(it))
            }
            entity.defaultPaymentMethod?.let {
                ProjectInfoRow(label = "Preferred Payment", value = it)
            }
            entity.paymentStatus?.let {
                ProjectInfoRow(label = "Payment Status", value = it)
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start
) {

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement
    ) {

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(16.dp)
        )

        Spacer(modifier = Modifier.width(spacing.sm))

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun LoadingState(
    padding: PaddingValues
) {

    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing.lg)
    ) {

        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl)
                .height(160.dp)
                .clip(RoundedCornerShape(radius.xl))
        )

        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl)
                .height(90.dp)
                .clip(RoundedCornerShape(radius.lg))
        )

        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl)
                .height(180.dp)
                .clip(RoundedCornerShape(radius.lg))
        )

        SkeletonLoader(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl)
                .height(240.dp)
                .clip(RoundedCornerShape(radius.lg))
        )
    }
}

@Composable
private fun ProjectTimelineItem(
    workLog: WorkLog,
    onNavigateToWorkDetails: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    
    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }

    val statusColor = when (workLog.status) {
        "Completed" -> colors.success
        "In Progress" -> colors.warning
        "Cancelled" -> colors.error
        else -> colors.primary
    }

    val displayTitle = remember(workLog.title, workLog.location) {
        if (workLog.location.isNotBlank()) {
            "${workLog.title} — ${workLog.location}"
        } else {
            workLog.title
        }
    }

    val subtitle = remember(workLog, dateFormat) {
        val parts = mutableListOf<String>()
        parts.add("#${workLog.id}")
        if (workLog.category.isNotBlank() && !workLog.category.equals(workLog.title, ignoreCase = true)) {
            parts.add(workLog.category)
        }
        parts.add(dateFormat.format(Date(workLog.date)))
        parts.joinToString(" • ")
    }

    SharedTimelineItem(
        title = displayTitle,
        subtitle = subtitle,
        icon = Icons.Rounded.Work,
        accentColor = statusColor,
        amount = "৳%,.0f".format(workLog.income),
        onClick = { onNavigateToWorkDetails(workLog.id) },
        modifier = modifier
    )
}

@Preview(
    name = "Network Details - Light", showBackground = true, showSystemUi = true
)
@Composable
private fun NetworkDetailsScreenPreview() {

    val sampleEntity = NetworkEntity(
        id = 1L,
        name = "Nazrul Islam",
        phone = "+8801712345678",
        whatsapp = "+8801712345678",
        email = "nazrul@example.com",
        relationshipType = "Client",
        companyName = "NexTrack Studio",
        jobTitle = "Product Designer",
        address = "Dhaka, Bangladesh",
        notes = "Very reliable client with long-term ongoing projects.",
        totalBusinessValue = 245000.0
    )

    val sampleAnalytics = MemberAnalytics(
        paymentReliabilityScore = 0.92f,
        totalTransactions = 18,
        memberSince = System.currentTimeMillis() - 1000L * 60 * 60 * 24 * 365,
        avgProjectValue = 35000.0,
        totalIncome = 245000.0,
        totalExpense = 45000.0,
        totalProjects = 12,
        completedProjects = 10,
        totalDues = 5,
        onTimeDuePayments = 4,
        lateDuePayments = 1,
        avgPaymentDelayDays = 2,
        lastActivityDate = System.currentTimeMillis() - 86400000L * 2,
        monthlyAvgIncome = 20000.0,
        topCategories = listOf("Software" to 150000.0, "Consulting" to 95000.0)
    )

    val sampleDues = listOf(
        Due(
            id = 1L,
            networkEntityId = 1L,
            totalAmount = 12000.0,
            dueDate = System.currentTimeMillis(),
            notes = "Website redesign payment",
            type = DueType.Receivable,
            status = "Pending"
        ), Due(
            id = 2L,
            networkEntityId = 1L,
            totalAmount = 8000.0,
            dueDate = System.currentTimeMillis() - 86400000L,
            notes = "Hosting renewal",
            type = DueType.Payable,
            status = "Partial"
        )
    )

    val sampleWorkLogs = listOf(
        WorkLog(
            id = 123L,
            networkEntityId = 1L,
            title = "Development",
            category = "Development",
            location = "Dhaka",
            date = System.currentTimeMillis() - 86400000L * 5,
            income = 50000.0,
            status = "In Progress"
        )
    )

    val activities = (sampleDues.map { MemberActivity.Debt(it) } +
            sampleWorkLogs.map { MemberActivity.Project(it) })
        .sortedByDescending { it.date }

    val sampleState = NetworkDetailsUiState.Success(
        entity = sampleEntity,
        analytics = sampleAnalytics,
        activities = activities,
        totalReceivable = 12000.0,
        totalPayable = 8000.0,
        transactions = emptyList()
    )

    MaterialTheme {

        Surface {

            SuccessContent(
                state = sampleState, padding = PaddingValues(), onNavigateToDueDetails = {}, onNavigateToWorkDetails = {})
        }
    }
}

@Preview(
    name = "Profile Hero", showBackground = true
)
@Composable
private fun ProfileHeroSectionPreview() {

    val entity = NetworkEntity(
        id = 1L,
        name = "Nazrul Islam",
        phone = "+8801712345678",
        relationshipType = "Business Partner",
        companyName = "NexTrack",
        address = "Dhaka",
        totalBusinessValue = 120000.0
    )

    MaterialTheme {

        Surface {

            ProfileHeroSection(entity)
        }
    }
}

@Preview(
    name = "Business Info", showBackground = true
)
@Composable
private fun BusinessInfoCardPreview() {

    val entity = NetworkEntity(
        id = 1L,
        name = "Nazrul Islam",
        phone = "+8801712345678",
        relationshipType = "Business Partner",
        companyName = "NexTrack Studio",
        jobTitle = "Product Designer",
        address = "Dhaka, Bangladesh",
        totalBusinessValue = 120000.0
    )

    MaterialTheme {
        Surface {
            BusinessInfoCard(
                entity = entity,
                modifier = Modifier.height(200.dp)
            )
        }
    }
}

@Preview(
    name = "Financial Overview", showBackground = true
)
@Composable
private fun FinanceOverviewPreview() {

    MaterialTheme {

        Surface {

            FinanceOverview(
                receivable = 25000.0, payable = 9000.0, totalValue = 150000.0
            )
        }
    }
}

@Preview(
    name = "Activity Item", showBackground = true
)
@Composable
private fun ActivityTimelineItemPreview() {

    val due = Due(
        id = 1L,
        networkEntityId = 1L,
        totalAmount = 15000.0,
        dueDate = System.currentTimeMillis(),
        notes = "Mobile app UI design",
        type = DueType.Receivable,
        status = "Pending"
    )

    MaterialTheme {

        Surface {

            ActivityTimelineItem(
                due = due, onNavigateToDueDetails = {})
        }
    }
}
