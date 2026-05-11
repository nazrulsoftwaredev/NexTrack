package com.nazrul.nextrack.features.network

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailsScreen(
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = Neutral950,
        topBar = {
            TopAppBar(
                title = { Text("Member Details", color = Neutral100, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                MemberProfileHeader()
            }
            
            item {
                MemberStatsGrid()
            }
            
            item {
                ActionButtonsRow()
            }
            
            item {
                Text(
                    "Recent Activity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Neutral100
                )
            }
            
            items(5) {
                ActivityHistoryItem()
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun MemberProfileHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        listOf(Primary500.copy(alpha = 0.2f), Neutral800)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "N",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Primary400
            )
        }
        
        Spacer(Modifier.height(16.dp))
        
        Text(
            "Nazrul",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Neutral100
        )
        Text(
            "Client • 01700-000000",
            style = MaterialTheme.typography.bodyMedium,
            color = Neutral500
        )
    }
}

@Composable
private fun MemberStatsGrid() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard("Total Received", "৳12,500", Success400, Modifier.weight(1f))
        StatCard("Total Pending", "৳2,396", Error400, Modifier.weight(1f))
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = Neutral900,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun ActionButtonsRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ActionButton(Icons.Rounded.Call, "Call", Modifier.weight(1f))
        ActionButton(Icons.AutoMirrored.Rounded.Message, "WhatsApp", Modifier.weight(1f))
        ActionButton(Icons.Rounded.NotificationsActive, "Remind", Modifier.weight(1f))
    }
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        onClick = {},
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = Neutral850,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f))
    ) {
        Column(
            Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = Neutral200, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral300)
        }
    }
}

@Composable
private fun ActivityHistoryItem() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = Neutral850.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).background(Success400, CircleShape))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Payment Received", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Neutral100)
                Text("Oct 24, 2023", style = MaterialTheme.typography.labelSmall, color = Neutral500)
            }
            Text("+৳500", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Success400)
        }
    }
}
