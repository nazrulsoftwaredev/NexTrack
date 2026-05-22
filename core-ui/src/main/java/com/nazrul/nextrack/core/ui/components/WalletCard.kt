package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.ui.theme.*

@Composable
fun WalletCard(
    name: String,
    type: String,
    balance: String,
    modifier: Modifier = Modifier,
    brandColor: Color = Primary500,
    accountNumber: String? = null,
    isLarge: Boolean = false
) {
    val height = if (isLarge) 180.dp else 130.dp
    val width = if (isLarge) 280.dp else 220.dp
    val shape = RoundedCornerShape(NexTheme.radius.xl)

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        brandColor.copy(alpha = 0.15f),
                        Neutral800,
                        Neutral850
                    )
                )
            )
    ) {
        // Subtle brand glow in the corner
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(brandColor.copy(alpha = 0.12f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset.Unspecified
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isLarge) 24.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name.ifBlank { "Untitled Wallet" },
                        style = if (isLarge) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        color = if (name.isBlank()) Neutral500 else Neutral100,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = type.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Neutral500,
                        letterSpacing = 1.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(if (isLarge) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(brandColor)
                )
            }

            Column {
                if (!accountNumber.isNullOrBlank()) {
                    Text(
                        text = if (isLarge) accountNumber.chunked(4).joinToString(" ") else "•••• ${accountNumber.takeLast(4)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Neutral500,
                        modifier = Modifier.padding(bottom = 4.dp),
                        letterSpacing = 1.5.sp
                    )
                }
                Text(
                    text = balance,
                    style = (if (isLarge) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall).copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Neutral100
                )
            }
        }
    }
}
