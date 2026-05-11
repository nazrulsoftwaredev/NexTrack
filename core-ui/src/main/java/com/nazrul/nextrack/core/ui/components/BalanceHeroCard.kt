package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.ui.theme.Neutral100
import com.nazrul.nextrack.core.ui.theme.Neutral200
import com.nazrul.nextrack.core.ui.theme.Neutral400
import com.nazrul.nextrack.core.ui.theme.Neutral750
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.Primary400
import com.nazrul.nextrack.core.ui.theme.Primary500

@Composable
fun BalanceHeroCard(
    balance: String,
    trend: String,
    greeting: String,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 20.dp)
) {
    Column(modifier = modifier
        .fillMaxWidth()
        .padding(contentPadding)) {
        Text(text = greeting, style = MaterialTheme.typography.bodyMedium, color = Neutral400)
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isVisible) balance else "••••••••",
                style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-1).sp),
                color = Neutral100,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Neutral750)
            ) {
                Icon(
                    imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = Neutral200,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(NexTheme.radius.full))
                .background(Primary500.copy(alpha = 0.1f))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Rounded.CallMade, null, tint = Primary400, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = trend, style = MaterialTheme.typography.labelLarge, color = Primary400)
        }
    }
}
