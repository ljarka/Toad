package com.github.ljarka.toad.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Rich, tranquil forest atmosphere backdrop with soft dappled canopy light pools so frosted
 * glass cards and the glass bottom navigation bar visibly refract depth and warmth.
 */
@Composable
fun ForestAtmosphereBackground(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF173524),
                    Color(0xFF10261A),
                    Color(0xFF132D1E),
                ),
            ),
        )
        // Soft filtered morning light pool (upper-right)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x523B7A54),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.24f),
                radius = size.width * 0.85f,
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.88f, size.height * 0.24f),
        )
        // Mossy canopy mist glow (mid-left)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x472E6947),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.12f, size.height * 0.56f),
                radius = size.width * 0.90f,
            ),
            radius = size.width * 0.90f,
            center = Offset(size.width * 0.12f, size.height * 0.56f),
        )
        // Subtle warm bark/sunbeam undertone (lower-right, softly refracts through glass nav bar)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x2ED4A373),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.82f, size.height * 0.88f),
                radius = size.width * 0.75f,
            ),
            radius = size.width * 0.75f,
            center = Offset(size.width * 0.82f, size.height * 0.88f),
        )
    }
}

/** Shared Haze frosted-glass modifier with dark-forest tint and subtle grain (borderless). */
fun Modifier.forestGlassBlur(
    hazeState: HazeState?,
    shape: Shape,
    tintColor: Color = ToadColors.ForestGlass,
    blurRadius: Dp = 24.dp,
): Modifier = if (hazeState != null) {
    this
        .clip(shape)
        .hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = ToadColors.ForestDeep,
                tint = HazeTint(tintColor),
                blurRadius = blurRadius,
                noiseFactor = 0.035f,
            ),
        )
} else {
    this
}

/** Borderless frosted dark-forest glass card with Haze backdrop blur. */
@Composable
fun ForestGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color = ToadColors.ForestGlass,
    hazeState: HazeState? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .forestGlassBlur(hazeState = hazeState, shape = shape, tintColor = containerColor)
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = if (hazeState != null) Color.Transparent else containerColor,
        contentColor = ToadColors.SoftWhite,
    ) {
        Box(content = content)
    }
}

/** Borderless translucent circular icon button with Haze backdrop blur over photography/video. */
@Composable
fun ForestIconCircle(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    containerColor: Color = ToadColors.ForestGlass,
    hazeState: HazeState? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .forestGlassBlur(hazeState = hazeState, shape = CircleShape, tintColor = containerColor, blurRadius = 18.dp),
        shape = CircleShape,
        color = if (hazeState != null) Color.Transparent else containerColor,
        contentColor = ToadColors.SoftWhite,
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

/** Serene pill button: soft-white primary CTA or borderless frosted-glass secondary action. */
@Composable
fun ForestPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    hazeState: HazeState? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 50.dp)
            .then(
                if (!primary) {
                    Modifier.forestGlassBlur(hazeState = hazeState, shape = shape, tintColor = ToadColors.ForestGlass)
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = when {
            primary -> ToadColors.SoftWhite
            hazeState != null -> Color.Transparent
            else -> ToadColors.ForestGlass
        },
        contentColor = if (primary) ToadColors.ForestDeep else ToadColors.SoftWhite,
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
