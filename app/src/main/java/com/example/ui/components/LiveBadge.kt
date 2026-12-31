package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BroadcastSky
import com.example.ui.theme.LiveCrimson

val LocalLowPowerMode = compositionLocalOf { false }

@Composable
fun LiveBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val lowPower = LocalLowPowerMode.current
    val dotAlpha = if (lowPower) {
        1f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dot_alpha",
        )
        animated
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(LiveCrimson.copy(alpha = 0.92f))
            .padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 5.dp else 6.dp)
                .alpha(dotAlpha)
                .clip(CircleShape)
                .background(Color.White),
        )
        Text(
            text = stringResource(R.string.live_badge),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}

@Composable
fun PlayingEqualizerBars(
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
) {
    val lowPower = LocalLowPowerMode.current
    val h1: Float
    val h2: Float
    val h3: Float
    if (lowPower) {
        h1 = 0.5f
        h2 = 0.9f
        h3 = 0.65f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "eq_bars")
        val a1 by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
            label = "h1",
        )
        val a2 by infiniteTransition.animateFloat(
            initialValue = 0.95f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
            label = "h2",
        )
        val a3 by infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(tween(370), RepeatMode.Reverse),
            label = "h3",
        )
        h1 = a1; h2 = a2; h3 = a3
    }

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height((14f * h1).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(barColor),
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .height((14f * h2).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(barColor),
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .height((14f * h3).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(barColor),
        )
    }
}
