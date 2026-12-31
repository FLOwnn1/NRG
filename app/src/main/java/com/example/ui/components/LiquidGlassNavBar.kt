package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppTab

/**
 * Lightweight, GPU-friendly Liquid Glass capsule surface that renders frosted translucent depth,
 * diagonal iridescent sheen, a refractive border rim, and a top specular highlight line.
 * Avoids heavy RenderEffect blur so scrolling and tab switching stay smooth on older TV boxes too.
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    cornerRadius: Dp = 28.dp,
    elevation: Dp = 14.dp,
    tintAlpha: Float = 0.80f,
): Modifier {
    val lowPower = LocalLowPowerMode.current
    val colors = MaterialTheme.colorScheme
    if (lowPower) {
        val flatRim = remember(colors.primary) {
            BorderStroke(width = 1.dp, color = colors.primary.copy(alpha = 0.30f))
        }
        return this
            .clip(shape)
            .background(colors.surfaceContainerLow.copy(alpha = (tintAlpha + 0.12f).coerceAtMost(0.96f)))
            .border(border = flatRim, shape = shape)
    }

    val glassBaseBrush = remember(colors.surfaceContainerHigh, colors.surfaceContainerLow, colors.background, tintAlpha) {
        Brush.verticalGradient(
            colors = listOf(
                colors.surfaceContainerHigh.copy(alpha = tintAlpha),
                colors.surfaceContainerLow.copy(alpha = (tintAlpha + 0.08f).coerceAtMost(0.95f)),
                colors.background.copy(alpha = (tintAlpha + 0.12f).coerceAtMost(0.96f)),
            ),
        )
    }
    val iridescentSheen = remember(colors.primary, colors.secondary) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                colors.primary.copy(alpha = 0.10f),
                Color.Transparent,
                colors.secondary.copy(alpha = 0.08f),
            ),
        )
    }
    val rimBorder = remember(colors.primary, colors.secondary) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.42f),
                    colors.primary.copy(alpha = 0.28f),
                    colors.secondary.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.10f),
                ),
            ),
        )
    }
    val specularHighlight = remember(colors.primary) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.48f),
                colors.primary.copy(alpha = 0.42f),
                Color.Transparent,
            ),
        )
    }

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = colors.primary.copy(alpha = 0.28f),
            spotColor = colors.primary.copy(alpha = 0.34f),
        )
        .clip(shape)
        .background(glassBaseBrush)
        .background(iridescentSheen)
        .drawBehind {
            val insetX = cornerRadius.toPx().coerceAtMost(size.width * 0.22f)
            val lineHeight = 1.2.dp.toPx()
            drawRoundRect(
                brush = specularHighlight,
                topLeft = Offset(insetX, 0.8.dp.toPx()),
                size = Size((size.width - insetX * 2f).coerceAtLeast(0f), lineHeight),
                cornerRadius = CornerRadius(lineHeight, lineHeight),
            )
        }
        .border(border = rimBorder, shape = shape)
}

/**
 * Floating Liquid Glass bottom navigation bar for Mobile edition with a spring-animated
 * translucent glass capsule indicator that glides between tabs.
 */
@Composable
fun LiquidGlassBottomNavBar(
    tabs: List<AppTab>,
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    iconContent: @Composable (tab: AppTab, selected: Boolean, tint: Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val outerShape = remember { RoundedCornerShape(28.dp) }
    val pillShape = remember { RoundedCornerShape(22.dp) }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    val pillFillBrush = remember(colors.primary, colors.primaryContainer, colors.secondary) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f),
                colors.primary.copy(alpha = 0.22f),
                colors.primaryContainer.copy(alpha = 0.26f),
            ),
        )
    }
    val pillRimBrush = remember(colors.primary) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.50f),
                colors.primary.copy(alpha = 0.55f),
                colors.primary.copy(alpha = 0.18f),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = outerShape,
                cornerRadius = 28.dp,
                elevation = 16.dp,
                tintAlpha = 0.78f,
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
        ) {
            val itemCount = tabs.size.coerceAtLeast(1)
            val tabWidth = maxWidth / itemCount
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "liquid_glass_indicator_offset",
            )

            // Sliding translucent Liquid Glass active pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp, vertical = 1.dp)
                    .clip(pillShape)
                    .background(pillFillBrush)
                    .border(
                        width = 1.dp,
                        brush = pillRimBrush,
                        shape = pillShape,
                    )
                    .drawBehind {
                        val sheenInset = size.width * 0.22f
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.36f),
                            topLeft = Offset(sheenInset, 1.5.dp.toPx()),
                            size = Size(size.width - sheenInset * 2f, 1.dp.toPx()),
                            cornerRadius = CornerRadius(2f, 2f),
                        )
                    },
            )

            // Interactive tab items (always >= 48.dp touch target)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                tabs.forEach { tab ->
                    val selected = tab == selectedTab
                    val itemTint by animateColorAsState(
                        targetValue = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.85f),
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "liquid_glass_tab_tint",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) colors.onBackground else colors.onSurfaceVariant.copy(alpha = 0.82f),
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "liquid_glass_label_tint",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = colors.primary.copy(alpha = 0.35f)),
                                onClick = { onSelectTab(tab) },
                            )
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            iconContent(tab, selected, itemTint)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
