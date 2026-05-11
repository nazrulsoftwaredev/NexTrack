package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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

    Box(
        modifier = modifier
            .width(width)
            .height(height)
    ) {
        // Ambient Glow behind the card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .blur(if (isLarge) 24.dp else 20.dp)
                .background(brandColor.copy(alpha = 0.15f), RoundedCornerShape(NexTheme.radius.xl))
        )

        // Main Card Surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(NexTheme.radius.xl))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Neutral800,
                            Neutral900
                        )
                    )
                )
        ) {
            // Subtle Noise/Texture Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                repeat(if (isLarge) 100 else 50) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.04f),
                        radius = 1f,
                        center = androidx.compose.ui.geometry.Offset(
                            x = (0..size.width.toInt()).random().toFloat(),
                            y = (0..size.height.toInt()).random().toFloat()
                        )
                    )
                }
            }

            // Brand Tint Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(brandColor.copy(alpha = 0.12f), Color.Transparent),
                            radius = if (isLarge) 800f else 600f
                        )
                    )
            )

            // Soft Light Reflection (Top Right)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path().apply {
                    moveTo(size.width * 0.4f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height * 0.6f)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        0f to Color.White.copy(alpha = 0.04f),
                        1f to Color.Transparent
                    )
                )
            }

            // Card Content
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
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = type.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Neutral400,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                    }
                    
                    // Small Brand Indicator
                    Box(
                        modifier = Modifier
                            .size(if (isLarge) 12.dp else 8.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(brandColor)
                    )
                }

                Column {
                    if (!accountNumber.isNullOrBlank()) {
                        Text(
                            text = if (isLarge) accountNumber.chunked(4).joinToString(" ") else "•••• ${accountNumber.takeLast(4)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Neutral400,
                            modifier = Modifier.padding(bottom = 6.dp),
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

            // Bottom Brand Accents
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.5f)
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(brandColor.copy(alpha = 0.6f), Color.Transparent)
                        )
                    )
            )
        }
    }
}
