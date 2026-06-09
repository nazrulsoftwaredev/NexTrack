package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

enum class ToastType {
    SUCCESS,       // Green - general success
    ERROR,         // Red - failures
    DELETE,        // Amber/Orange - destructive actions
    INCOME,        // Emerald - money received
    EXPENSE,       // Rose - money spent
    TRANSFER,      // Blue - money moved
    WORK,          // Purple - work/task related
    DUE,           // Cyan - due/payment related
    GOAL,          // Gold - goal achievements
    BACKUP,        // Slate - backup/sync
    CONTACT        // Teal - network/contact
}

data class ToastEvent(val message: String, val type: ToastType = ToastType.SUCCESS)

object ToastChannel {
    private val _events = Channel<ToastEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun show(message: String, type: ToastType) {
        _events.trySend(ToastEvent(message, type))
    }

    fun success(message: String) {
        _events.trySend(ToastEvent(message, ToastType.SUCCESS))
    }

    fun error(message: String) {
        _events.trySend(ToastEvent(message, ToastType.ERROR))
    }

    fun delete(message: String) {
        _events.trySend(ToastEvent(message, ToastType.DELETE))
    }

    fun income(message: String) {
        _events.trySend(ToastEvent(message, ToastType.INCOME))
    }

    fun expense(message: String) {
        _events.trySend(ToastEvent(message, ToastType.EXPENSE))
    }

    fun transfer(message: String) {
        _events.trySend(ToastEvent(message, ToastType.TRANSFER))
    }

    fun work(message: String) {
        _events.trySend(ToastEvent(message, ToastType.WORK))
    }

    fun due(message: String) {
        _events.trySend(ToastEvent(message, ToastType.DUE))
    }

    fun goal(message: String) {
        _events.trySend(ToastEvent(message, ToastType.GOAL))
    }

    fun backup(message: String) {
        _events.trySend(ToastEvent(message, ToastType.BACKUP))
    }

    fun contact(message: String) {
        _events.trySend(ToastEvent(message, ToastType.CONTACT))
    }
}

@Composable
fun AppToastHost(modifier: Modifier = Modifier) {
    var currentToast by remember { mutableStateOf<ToastEvent?>(null) }
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()

    // Swipe-to-dismiss & pause state
    var offsetX by remember { mutableFloatStateOf(0f) }
    val dismissThreshold = with(LocalDensity.current) { 120.dp.toPx() }
    var isDraggingOrHolding by remember { mutableStateOf(false) }

    // Progress Animatable
    val progress = remember { Animatable(1f) }

    // Coroutine job reference for managing toast active lifetime
    var activeJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        ToastChannel.events.collect { event ->
            // Preemption: cancel active job and wait for exit animation if it was showing
            if (activeJob?.isActive == true) {
                activeJob?.cancel()
                currentToast = null
                delay(300L) // Wait for exit animation to finish
            }

            // Trigger haptic feedback
            if (event.type == ToastType.ERROR || event.type == ToastType.DELETE) {
                haptic.heavy()
            } else {
                haptic.tick()
            }

            // Reset swipe offset for new toast
            offsetX = 0f
            currentToast = event

            val displayDuration = if (event.type == ToastType.ERROR) 3500f else 2800f
            
            // Launch the display duration countdown job
            activeJob = launch {
                try {
                    progress.snapTo(1f)
                    var remainingMillis = displayDuration
                    val tickRate = 16L
                    while (remainingMillis > 0f) {
                        if (!isDraggingOrHolding) {
                            delay(tickRate)
                            remainingMillis = (remainingMillis - tickRate).coerceAtLeast(0f)
                            progress.snapTo(remainingMillis / displayDuration)
                        } else {
                            delay(50L) // Yield to avoid busy-looping while paused
                        }
                    }
                } finally {
                    currentToast = null
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = currentToast != null,
            enter = slideInVertically(
                initialOffsetY = { it + 60 },
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            ) + scaleIn(
                initialScale = 0.85f,
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = slideOutVertically(
                targetOffsetY = { it + 40 },
                animationSpec = tween(280, easing = FastOutSlowInEasing)
            ) + fadeOut(
                animationSpec = tween(220)
            ) + scaleOut(
                targetScale = 0.92f,
                animationSpec = tween(280)
            ),
            label = "ToastVisibility"
        ) {
            currentToast?.let { toast ->
                val style = toastStyle(toast.type)

                // Icon entrance scale pulse
                val iconScale = remember { Animatable(0.5f) }
                LaunchedEffect(toast) {
                    iconScale.snapTo(0.5f)
                    iconScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.45f,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }

                // Swipe alpha/scale for dismiss feedback
                val swipeFraction = (offsetX.absoluteValue / dismissThreshold).coerceIn(0f, 1f)
                val swipeAlpha by animateFloatAsState(
                    targetValue = 1f - (swipeFraction * 0.6f),
                    animationSpec = tween(80),
                    label = "swipeAlpha"
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .widthIn(max = 420.dp)
                        .offset { IntOffset(offsetX.roundToInt(), 0) }
                        .alpha(swipeAlpha)
                        .pointerInput(toast) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                isDraggingOrHolding = true
                                
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change != null && change.pressed) {
                                        val dragAmount = change.position.x - change.previousPosition.x
                                        offsetX += dragAmount
                                        change.consume()
                                    }
                                } while (event.changes.any { it.pressed })
                                
                                isDraggingOrHolding = false
                                
                                if (offsetX.absoluteValue > dismissThreshold) {
                                    activeJob?.cancel()
                                } else {
                                    scope.launch {
                                        val animatable = Animatable(offsetX)
                                        animatable.animateTo(
                                            0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        ) {
                                            offsetX = value
                                        }
                                    }
                                }
                            }
                        }
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = style.accentColor.copy(alpha = 0.20f),
                            spotColor = style.accentColor.copy(alpha = 0.30f)
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF1E2030),
                                    Color(0xFF171923)
                                )
                            )
                        )
                        .drawBehind {
                            // Subtle accent top edge glow
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        style.accentColor.copy(alpha = 0.15f),
                                        style.accentColor.copy(alpha = 0.25f),
                                        style.accentColor.copy(alpha = 0.15f),
                                        Color.Transparent
                                    )
                                ),
                                topLeft = Offset.Zero,
                                size = Size(size.width, 1.5.dp.toPx())
                            )
                            // Left accent edge
                            drawRoundRect(
                                color = style.accentColor.copy(alpha = 0.08f),
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(20.dp.toPx()),
                                style = Stroke(width = 0.75.dp.toPx())
                            )
                        }
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .padding(
                                    start = 14.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = 8.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Animated icon with accent ring
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .scale(iconScale.value),
                                contentAlignment = Alignment.Center
                            ) {
                                // Outer glow ring
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .drawBehind {
                                            drawCircle(
                                                color = style.accentColor.copy(alpha = 0.10f),
                                                radius = size.minDimension / 2
                                            )
                                            drawCircle(
                                                color = style.accentColor.copy(alpha = 0.20f),
                                                radius = size.minDimension / 2,
                                                style = Stroke(width = 1.5.dp.toPx())
                                            )
                                        }
                                )
                                // Inner filled circle
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(
                                            color = style.accentColor.copy(alpha = 0.18f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = style.icon,
                                        contentDescription = null,
                                        tint = style.accentColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // Message text
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = style.label,
                                    color = style.accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    lineHeight = 12.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = toast.message,
                                    color = Color(0xFFE8ECF4),
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Floating progress bar with rounded ends
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            // Animated fill
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = progress.value)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                style.accentColor.copy(alpha = 0.4f),
                                                style.accentColor.copy(alpha = 0.8f),
                                                style.accentColor
                                            )
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ToastStyle(
    val accentColor: Color,
    val icon: ImageVector,
    val label: String
)

private fun toastStyle(type: ToastType): ToastStyle = when (type) {
    ToastType.SUCCESS -> ToastStyle(Color(0xFF10B981), Icons.Rounded.CheckCircle, "SUCCESS")
    ToastType.ERROR -> ToastStyle(Color(0xFFEF4444), Icons.Rounded.Error, "ERROR")
    ToastType.DELETE -> ToastStyle(Color(0xFFF59E0B), Icons.Rounded.Delete, "DELETED")
    ToastType.INCOME -> ToastStyle(Color(0xFF06B6D4), Icons.Rounded.ArrowDownward, "INCOME")
    ToastType.EXPENSE -> ToastStyle(Color(0xFFF43F5E), Icons.Rounded.ArrowUpward, "EXPENSE")
    ToastType.TRANSFER -> ToastStyle(Color(0xFF3B82F6), Icons.Rounded.SwapHoriz, "TRANSFER")
    ToastType.WORK -> ToastStyle(Color(0xFF8B5CF6), Icons.Rounded.Work, "WORK")
    ToastType.DUE -> ToastStyle(Color(0xFFF97316), Icons.Rounded.Receipt, "DUE")
    ToastType.GOAL -> ToastStyle(Color(0xFFEAB308), Icons.Rounded.EmojiEvents, "GOAL")
    ToastType.BACKUP -> ToastStyle(Color(0xFF6366F1), Icons.Rounded.CloudDone, "BACKUP")
    ToastType.CONTACT -> ToastStyle(Color(0xFF14B8A6), Icons.Rounded.PersonAdd, "CONTACT")
}
