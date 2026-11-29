package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing

// اسکلت بارگذاری مسطح با پالس ملایم و گوشه‌های ۱۲ دی‌پی
@Composable
fun LoadingSkeletonBox(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    cornerRadius: Dp = 12.dp
) {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha))
    )
}

@Composable
fun LoadingSkeletonCard(modifier: Modifier = Modifier) {
    AppCard(modifier = modifier, contentPadding = PaddingValues(Spacing.lg)) {
        LoadingSkeletonBox(modifier = Modifier.fillMaxWidth(0.55f), height = 18.dp, cornerRadius = 8.dp)
        Spacer(Modifier.height(Spacing.sm))
        LoadingSkeletonBox(modifier = Modifier.fillMaxWidth(), height = 14.dp, cornerRadius = 8.dp)
        Spacer(Modifier.height(Spacing.xs))
        LoadingSkeletonBox(modifier = Modifier.fillMaxWidth(0.75f), height = 14.dp, cornerRadius = 8.dp)
    }
}

@Composable
fun LoadingSkeletonList(
    count: Int = 3,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md), modifier = modifier.fillMaxWidth()) {
        repeat(count) { LoadingSkeletonCard() }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoadingSkeletonPreview() {
    ParrotYarTheme {
        LoadingSkeletonList(count = 2, modifier = Modifier.padding(Spacing.lg))
    }
}
