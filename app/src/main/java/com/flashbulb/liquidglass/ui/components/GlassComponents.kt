package com.flashbulb.liquidglass.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flashbulb.liquidglass.data.FilterPreset
import com.flashbulb.liquidglass.ui.theme.GlassPalette

/**
 * Core Liquid Glass container with translucent vertical refraction gradient
 * and a crisp specular hairline rim optimized for smooth 120Hz rendering.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintTop: Color = GlassPalette.GlassFillTop,
    tintBottom: Color = GlassPalette.GlassFillBottom,
    borderTop: Color = GlassPalette.SpecularTop,
    borderBottom: Color = GlassPalette.SpecularBottom,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(listOf(tintTop, tintBottom)),
                shape = shape
            )
            .border(
                width = borderWidth,
                brush = Brush.verticalGradient(listOf(borderTop, borderBottom)),
                shape = shape
            ),
        content = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 44.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "glass_icon_scale"
    )

    val tintTop = if (active) GlassPalette.AccentGold.copy(alpha = 0.36f) else Color(0x36FFFFFF)
    val tintBottom = if (active) GlassPalette.AccentGold.copy(alpha = 0.16f) else Color(0x16FFFFFF)
    val borderTop = if (active) GlassPalette.AccentGold.copy(alpha = 0.85f) else GlassPalette.SpecularTop
    val iconColor = when {
        !enabled -> GlassPalette.TextMuted
        active -> GlassPalette.AccentGold
        else -> GlassPalette.TextPrimary
    }

    GlassSurface(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        tintTop = tintTop,
        tintBottom = tintBottom,
        borderTop = borderTop,
        borderBottom = Color(0x1EFFFFFF)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier
                .size(20.dp)
                .align(Alignment.Center)
        )
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "glass_chip_scale"
    )

    val tintTop = if (selected) GlassPalette.AccentGold else Color(0x28FFFFFF)
    val tintBottom = if (selected) Color(0xFFD99A2E) else Color(0x12FFFFFF)
    val borderTop = if (selected) Color(0xCCFFF6DA) else Color(0x4DFFFFFF)
    val textColor = when {
        !enabled -> GlassPalette.TextMuted
        selected -> GlassPalette.Obsidian
        else -> GlassPalette.TextPrimary
    }

    GlassSurface(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 38.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        tintTop = tintTop,
        tintBottom = tintBottom,
        borderTop = borderTop,
        borderBottom = if (selected) Color(0x66B47B1B) else Color(0x14FFFFFF)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = if (leading != null) 10.dp else 14.dp, vertical = 8.dp)
                .align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (leading != null) leading()
            Text(
                text = label,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FilterSwatchDot(preset: FilterPreset, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(preset.swatchB, preset.swatchA, preset.swatchC)
                )
            )
            .border(1.dp, Color(0x66FFFFFF), CircleShape)
    )
}

@Composable
fun GlassShutterButton(
    isCancelling: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "shutter_scale"
    )

    val capBrush = if (isCancelling) {
        Brush.verticalGradient(listOf(Color(0xFFFDE047), GlassPalette.AccentGold))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFF6B57), GlassPalette.AccentShutter))
    }

    GlassSurface(
        modifier = modifier
            .size(84.dp)
            .scale(scale)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        tintTop = Color(0x3DFFFFFF),
        tintBottom = Color(0x14FFFFFF),
        borderTop = Color(0x99FFFFFF),
        borderBottom = Color(0x28FFFFFF),
        borderWidth = 1.5.dp
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(if (enabled) capBrush else Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF334155))))
                .border(2.dp, Color(0x55FFFFFF), CircleShape)
        )
    }
}
