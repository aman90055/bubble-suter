package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ThreeDCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White.copy(alpha = 0.06f),
    depthColor: Color = Color.Black.copy(alpha = 0.4f),
    cornerRadius: Dp = 20.dp,
    depthHeight: Dp = 6.dp,
    borderColor: Color = Color.White.copy(alpha = 0.1f),
    borderWidth: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .height(IntrinsicSize.Min)
    ) {
        // 1. Bottom Shadow Layer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .matchParentSize()
                .padding(top = depthHeight)
                .background(
                    color = depthColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
        )

        // 2. Main Content Plate with fine glossy border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .background(
                    color = containerColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .border(
                    width = borderWidth,
                    color = borderColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .clip(RoundedCornerShape(cornerRadius))
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                content()
            }
        }
    }
}
