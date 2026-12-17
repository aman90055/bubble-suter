package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ThreeDButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color,
    depthColor: Color,
    cornerRadius: Dp = 16.dp,
    depthHeight: Dp = 6.dp,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val offsetAnimation by animateDpAsState(
        targetValue = if (isPressed && enabled) depthHeight else 0.dp,
        animationSpec = tween(durationMillis = 80),
        label = "PressOffset"
    )

    Box(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // 1. Bottom Darker Depth Shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .matchParentSize()
                .padding(top = depthHeight)
                .background(
                    color = if (enabled) depthColor else depthColor.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(cornerRadius)
                )
        )

        // 2. Top Interactive Surface Plate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .offset(y = offsetAnimation)
                .background(
                    color = if (enabled) containerColor else containerColor.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(cornerRadius)
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                content()
            }
        }
    }
}
