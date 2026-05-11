package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.Neutral400
import com.nazrul.nextrack.core.ui.theme.Primary500
import java.util.Calendar

@Composable
fun SmartHeader(
    userName: String,
    onProfileClick: () -> Unit,
    insight: String? = null
) {
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = statusBarPadding + 12.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = getGreeting(),
                style = MaterialTheme.typography.bodyMedium,
                color = Neutral400
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$userName 👋",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            
            if (insight != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = CircleShape,
                    color = Primary500.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Primary500, CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = insight,
                            style = MaterialTheme.typography.labelMedium,
                            color = Primary500,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
        
        // Profile Avatar with Notification Badge
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                onClick = onProfileClick,
                shape = CircleShape,
                color = Primary500.copy(alpha = 0.1f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = userName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Primary500
                    )
                }
            }
            // Notification Badge
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(Color.Red, CircleShape)
                    .padding(2.dp)
            )
        }
    }
}

private fun getGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 0..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        else -> "Good Evening"
    }
}
