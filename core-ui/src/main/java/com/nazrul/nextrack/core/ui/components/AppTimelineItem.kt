package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.Dimensions
import com.nazrul.nextrack.core.ui.theme.OnSurface
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.core.ui.theme.Typography

@Composable
fun AppTimelineItem(
    title: String,
    time: String,
    description: String? = null,
    isLast: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = Dimensions.SpacingLarge)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(Dimensions.IconMedium)
        ) {
            Box(
                modifier = Modifier
                    .size(Dimensions.SpacingMedium)
                    .background(Primary, CircleShape)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(Primary.copy(alpha = 0.3f))
                )
            }
        }

        Spacer(modifier = Modifier.width(Dimensions.SpacingLarge))

        Column(
            modifier = Modifier
                .padding(bottom = Dimensions.SpacingLarge)
        ) {
            Text(
                text = time,
                style = Typography.labelLarge,
                color = OnSurface.copy(alpha = 0.6f)
            )
            Text(
                text = title,
                style = Typography.bodyLarge,
                color = OnSurface
            )
            if (description != null) {
                Spacer(modifier = Modifier.height(Dimensions.SpacingSmall))
                Text(
                    text = description,
                    style = Typography.bodyMedium,
                    color = OnSurface.copy(alpha = 0.7f)
                )
            }
        }
    }
}
