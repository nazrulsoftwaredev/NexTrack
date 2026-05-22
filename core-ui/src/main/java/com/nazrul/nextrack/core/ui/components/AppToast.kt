package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

    LaunchedEffect(Unit) {
        ToastChannel.events.collect { event ->
            currentToast = event
            delay(2500)
            currentToast = null
        }
    }

    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = currentToast != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            currentToast?.let { toast ->
                val style = toastStyle(toast.type)
                Row(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .background(style.bg, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(style.icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        toast.message,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

private data class ToastStyle(val bg: Color, val icon: ImageVector)

private fun toastStyle(type: ToastType): ToastStyle = when (type) {
    ToastType.SUCCESS -> ToastStyle(Color(0xFF059669), Icons.Rounded.CheckCircle)
    ToastType.ERROR -> ToastStyle(Color(0xFFDC2626), Icons.Rounded.Error)
    ToastType.DELETE -> ToastStyle(Color(0xFFD97706), Icons.Rounded.Delete)
    ToastType.INCOME -> ToastStyle(Color(0xFF10B981), Icons.Rounded.ArrowDownward)
    ToastType.EXPENSE -> ToastStyle(Color(0xFFF43F5E), Icons.Rounded.ArrowUpward)
    ToastType.TRANSFER -> ToastStyle(Color(0xFF3B82F6), Icons.Rounded.SwapHoriz)
    ToastType.WORK -> ToastStyle(Color(0xFF8B5CF6), Icons.Rounded.Work)
    ToastType.DUE -> ToastStyle(Color(0xFF06B6D4), Icons.Rounded.Receipt)
    ToastType.GOAL -> ToastStyle(Color(0xFFF59E0B), Icons.Rounded.EmojiEvents)
    ToastType.BACKUP -> ToastStyle(Color(0xFF64748B), Icons.Rounded.CloudDone)
    ToastType.CONTACT -> ToastStyle(Color(0xFF14B8A6), Icons.Rounded.PersonAdd)
}
