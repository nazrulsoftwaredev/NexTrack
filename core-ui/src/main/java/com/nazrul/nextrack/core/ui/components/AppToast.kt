package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.receiveAsFlow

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

    LaunchedEffect(Unit) {
        ToastChannel.events.collect { event ->
            // Trigger a soft haptic tick for success/info, or a heavier one for errors/deletions
            if (event.type == ToastType.ERROR || event.type == ToastType.DELETE) {
                haptic.heavy()
            } else {
                haptic.tick()
            }
            currentToast = event
            delay(2800) // Slightly longer to allow the progress animation to feel complete
            currentToast = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedContent(
            targetState = currentToast,
            transitionSpec = {
                if (initialState != null && targetState != null) {
                    // Smooth vertical roll transition between active toasts
                    (slideInVertically(initialOffsetY = { it / 2 }) + fadeIn()).togetherWith(
                        slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut()
                    )
                } else {
                    // Standard spring entrance/exit from bottom
                    (slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn()).togetherWith(
                        slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) + fadeOut()
                    )
                }
            },
            label = "ToastTransition"
        ) { toast ->
            if (toast != null) {
                val style = toastStyle(toast.type)
                
                // Track progress animation from 1f to 0f
                val progress = remember { androidx.compose.animation.core.Animatable(1f) }
                LaunchedEffect(toast) {
                    progress.animateTo(
                        targetValue = 0f,
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = 2800,
                            easing = androidx.compose.animation.core.LinearEasing
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 400.dp) // Maintain a clean width on larger screens
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = style.accentColor.copy(alpha = 0.25f),
                            spotColor = style.accentColor.copy(alpha = 0.35f)
                        )
                        .background(
                            color = Color(0xF0181920), // Dark premium slate background
                            shape = RoundedCornerShape(24.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = style.accentColor.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .padding(start = 12.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Styled Circle Icon
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = style.accentColor.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(18.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = null,
                                tint = style.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        Text(
                            text = toast.message,
                            color = Color(0xFFF1F5F9), // Crisp near-white text
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    // Progress bar indicating remaining duration
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(progress.value)
                            .height(2.5.dp)
                            .background(style.accentColor.copy(alpha = 0.6f))
                    )
                }
            }
        }
    }
}

private data class ToastStyle(val accentColor: Color, val icon: ImageVector)

private fun toastStyle(type: ToastType): ToastStyle = when (type) {
    ToastType.SUCCESS -> ToastStyle(Color(0xFF10B981), Icons.Rounded.CheckCircle)
    ToastType.ERROR -> ToastStyle(Color(0xFFEF4444), Icons.Rounded.Error)
    ToastType.DELETE -> ToastStyle(Color(0xFFF59E0B), Icons.Rounded.Delete)
    ToastType.INCOME -> ToastStyle(Color(0xFF06B6D4), Icons.Rounded.ArrowDownward)
    ToastType.EXPENSE -> ToastStyle(Color(0xFFF43F5E), Icons.Rounded.ArrowUpward)
    ToastType.TRANSFER -> ToastStyle(Color(0xFF3B82F6), Icons.Rounded.SwapHoriz)
    ToastType.WORK -> ToastStyle(Color(0xFF8B5CF6), Icons.Rounded.Work)
    ToastType.DUE -> ToastStyle(Color(0xFFF97316), Icons.Rounded.Receipt)
    ToastType.GOAL -> ToastStyle(Color(0xFFEAB308), Icons.Rounded.EmojiEvents)
    ToastType.BACKUP -> ToastStyle(Color(0xFF6366F1), Icons.Rounded.CloudDone)
    ToastType.CONTACT -> ToastStyle(Color(0xFF14B8A6), Icons.Rounded.PersonAdd)
}
