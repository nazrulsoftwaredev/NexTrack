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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
                    onNavigateToDueDetails = onNavigateToDueDetails
                )
            }
        }
    }
}

@Composable
private fun SuccessContent(
    state: NetworkDetailsUiState.Success,
    padding: PaddingValues,
    onNavigateToDueDetails: (Long) -> Unit
) {
    val spacing = NexTheme.spacing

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

        item {
            QuickActionsSection(state.entity)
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

        if (state.dues.isNotEmpty()) {

            item {
                SectionTitle(
                    title = "Recent Activities",
                    icon = Icons.Rounded.Timeline,
                    modifier = Modifier.padding(horizontal = spacing.xxl, vertical = spacing.sm)
                )
            }

            items(state.dues) { due ->
                ActivityTimelineItem(
                    due = due,
                    onNavigateToDueDetails = onNavigateToDueDetails,
                    modifier = Modifier.padding(horizontal = spacing.xl)
                )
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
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

    val sampleState = NetworkDetailsUiState.Success(
        entity = sampleEntity,
        analytics = sampleAnalytics,
        dues = sampleDues,
        totalReceivable = 12000.0,
        totalPayable = 8000.0,
        recentTransactions = emptyList()
    )

    MaterialTheme {

        Surface {

            SuccessContent(
                state = sampleState, padding = PaddingValues(), onNavigateToDueDetails = {})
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
