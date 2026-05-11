package com.nazrul.nextrack.features.network

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.*
import kotlin.math.abs

data class RecentActivityUi(
    val memberId: Long,
    val name: String,
    val amount: String,
    val type: String,
    val time: String,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkScreen(
    onNavigateToAddNetworkEntity: () -> Unit = {},
    onNavigateToRequest: () -> Unit = {},
    onNavigateToSettlement: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {},
    onNavigateToMemberDetails: (Long) -> Unit = {},
    viewModel: NetworkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    Scaffold(
        containerColor = Neutral950,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddNetworkEntity,
                containerColor = Primary500,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 80.dp) // Adjust for dock
            ) {
                Icon(Icons.Rounded.PersonAdd, "Add Member")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Background Subtle Glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Primary500.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (val state = uiState) {
                    is NetworkUiState.Loading -> LoadingState()
                    is NetworkUiState.Success -> {
                        val filteredMembers = state.members.filter {
                            (selectedCategory == "All" || it.entity.type == selectedCategory) &&
                                    (it.entity.name.contains(searchQuery, ignoreCase = true) ||
                                            it.entity.phone.contains(searchQuery))
                        }

                        NetworkContent(
                            totalBalance = state.totalBalance,
                            memberCount = state.members.size,
                            members = filteredMembers,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            selectedCategory = selectedCategory,
                            onCategorySelect = { selectedCategory = it },
                            onDelete = { viewModel.deleteEntity(it.entity) },
                            onAddMember = onNavigateToAddNetworkEntity,
                            onRequest = onNavigateToRequest,
                            onSettle = onNavigateToSettlement,
                            onRemind = onNavigateToReminders,
                            onOpenMember = onNavigateToMemberDetails
                        )
                    }
                    is NetworkUiState.Error -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = "Error: ${state.message}", color = Error500)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NetworkContent(
    totalBalance: Double,
    memberCount: Int,
    members: List<NetworkMemberUiModel>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    onDelete: (NetworkMemberUiModel) -> Unit,
    onAddMember: () -> Unit,
    onRequest: () -> Unit,
    onSettle: () -> Unit,
    onRemind: () -> Unit,
    onOpenMember: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NetworkHeaderStrip(
                totalBalance = totalBalance,
                memberCount = memberCount,
                pendingCount = members.count { it.balance != 0.0 }
            )
        }

        item {
            NetworkSearchAndFilter(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                selectedCategory = selectedCategory,
                onCategorySelect = onCategorySelect
            )
        }

        item {
            QuickActionsRow(
                onAddMember = onAddMember,
                onRequest = onRequest,
                onSettle = onSettle,
                onRemind = onRemind
            )
        }

        if (members.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Neutral100,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                )
            }
            item {
                RecentActivityRow(onOpenMember = onOpenMember)
            }
        }

        if (members.isEmpty()) {
            item { EmptyNetworkState() }
        } else {
            items(
                items = members,
                key = { it.entity.id }
            ) { member ->
                SwipeableNetworkCard(
                    member = member,
                    onDelete = { onDelete(member) },
                    onClick = { onOpenMember(member.entity.id) }
                )
            }
        }
    }
}

@Composable
fun NetworkHeaderStrip(totalBalance: Double, memberCount: Int, pendingCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val balanceColor = if (totalBalance >= 0) Success400 else Error400
        DashboardPill(
            label = if (totalBalance >= 0) "+৳%,.0f".format(totalBalance) else "-৳%,.0f".format(abs(totalBalance)),
            color = balanceColor,
            modifier = Modifier.weight(1f)
        )
        DashboardPill(
            label = "$memberCount Members",
            color = Primary400,
            modifier = Modifier.weight(1f)
        )
        DashboardPill(
            label = "$pendingCount Pending",
            color = Warning400,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DashboardPill(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.15f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun NetworkSearchAndFilter(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(NexTheme.radius.md))
                .border(1.dp, Neutral700.copy(alpha = 0.3f), RoundedCornerShape(NexTheme.radius.md)),
            placeholder = { Text("Search your contacts...", color = Neutral500, style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Neutral500, modifier = Modifier.size(20.dp)) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Neutral850.copy(alpha = 0.6f),
                unfocusedContainerColor = Neutral850.copy(alpha = 0.6f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Primary500,
                focusedTextColor = Neutral100,
                unfocusedTextColor = Neutral100
            ),
            singleLine = true
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 4.dp)
        ) {
            val categories = listOf("All", "Friend", "Family", "Business", "Client")
            items(categories) { category ->
                val selected = selectedCategory == category
                Surface(
                    onClick = { onCategorySelect(category) },
                    shape = CircleShape,
                    color = if (selected) Primary500.copy(alpha = 0.15f) else Neutral800.copy(alpha = 0.7f),
                    border = if (selected) BorderStroke(1.dp, Primary500.copy(alpha = 0.5f)) else null
                ) {
                    Text(
                        text = category,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Primary400 else Neutral400,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionsRow(
    onRequest: () -> Unit,
    onSettle: () -> Unit,
    onRemind: () -> Unit,
    onAddMember: () -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        item { QuickActionButton("Add", Icons.Rounded.PersonAdd, Primary400, onAddMember) }
        item { QuickActionButton("Request", Icons.Rounded.ArrowDownward, Success400, onRequest) }
        item { QuickActionButton("Settle", Icons.Rounded.CheckCircle, Warning400, onSettle) }
        item { QuickActionButton("Remind", Icons.Rounded.NotificationsActive, Error400, onRemind) }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .width(92.dp)
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = Neutral100, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun RecentActivityRow(onOpenMember: (Long) -> Unit) {
    val activities = listOf(
        RecentActivityUi(1, "Nazrul paid ৳500", "৳500", "Payment", "2d ago", Success400),
        RecentActivityUi(2, "Requested ৳1.2k", "৳1.2k", "Request", "5d ago", Warning400),
        RecentActivityUi(3, "Settle with Sifat", "Full", "Settle", "1w ago", Primary400)
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        items(activities) { activity ->
            ActivityItem(activity) { onOpenMember(activity.memberId) }
        }
    }
}

@Composable
private fun ActivityItem(activity: RecentActivityUi, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = Neutral850.copy(alpha = 0.4f),
        border = BorderStroke(0.5.dp, Neutral700.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(6.dp).background(activity.color, CircleShape))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(activity.name, style = MaterialTheme.typography.labelLarge, color = Neutral100, fontWeight = FontWeight.Medium)
                Text(activity.time, style = MaterialTheme.typography.labelSmall, color = Neutral500)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableNetworkCard(
    member: NetworkMemberUiModel,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val color by animateColorAsState(
                when (dismissState.targetValue) {
                    SwipeToDismissBoxValue.EndToStart -> Error500.copy(alpha = 0.2f)
                    else -> Color.Transparent
                }, label = "color"
            )
            
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, color)
                        )
                    )
                    .padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Error400)
            }
        }
    ) {
        NetworkContactCard(member, onClick)
    }
}

@Composable
fun NetworkContactCard(member: NetworkMemberUiModel, onClick: () -> Unit) {
    AppCard(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick),
        containerColor = Neutral850.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.03f), Color.Transparent)
                )
            )
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compact Avatar
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                listOf(Primary500.copy(alpha = 0.2f), Neutral800)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = member.entity.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Primary400
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.entity.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral100
                    )
                    Text(
                        text = "${member.entity.type} • ${member.entity.phone}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Neutral500
                    )
                }

                if (member.balance != 0.0) {
                    val color = if (member.balance > 0) Success400.copy(alpha = 0.9f) else Error400.copy(alpha = 0.9f)
                    val prefix = if (member.balance > 0) "+" else "-"
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$prefix৳%,.0f".format(abs(member.balance)),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                        Surface(
                            color = color.copy(alpha = 0.1f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = if (member.balance > 0) "Incoming" else "Outgoing",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = color,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    Text(text = "Settled", style = MaterialTheme.typography.labelSmall, color = Neutral600)
                }
            }
        }
    }
}

@Composable
fun EmptyNetworkState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(100.dp).clip(CircleShape).background(Neutral850),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(40.dp), tint = Primary500.copy(alpha = 0.4f))
        }
        Text("Your network is empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
        Text("Start adding contacts to track your financial relationships.", style = MaterialTheme.typography.bodySmall, color = Neutral500, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 48.dp))
    }
}

@Composable
fun LoadingState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(6) {
            SkeletonLoader(modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(24.dp)))
        }
    }
}
