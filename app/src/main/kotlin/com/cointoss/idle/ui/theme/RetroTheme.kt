package com.cointoss.idle.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object RetroColors {
    val BgDeep = Color(0xFF0C1021)
    val BgSkyTop = Color(0xFF0B1026)
    val BgSkyBottom = Color(0xFF1D274D)
    val PanelDark = Color(0xFF161B33)
    val PanelMid = Color(0xFF21294A)
    val PanelElevated = Color(0xFF2B355E)
    val BorderLight = Color(0xFF4F5D95)
    val BorderDark = Color(0xFF070A14)
    val Gold = Color(0xFFFFD54F)
    val GoldDark = Color(0xFFD97706)
    val Emerald = Color(0xFF4ADE80)
    val EmeraldDark = Color(0xFF15803D)
    val Cyan = Color(0xFF38BDF8)
    val Magenta = Color(0xFFE879F9)
    val MagentaDark = Color(0xFF9333EA)
    val Rose = Color(0xFFFB7185)
    val RoseDark = Color(0xFFBE123C)
    val TextLight = Color(0xFFF8FAFC)
    val TextMuted = Color(0xFF94A3B8)
    val DisabledBg = Color(0xFF282E45)
    val DisabledBorder = Color(0xFF3D4566)
}

data class ResponsiveMetrics(
    val isTwoPane: Boolean,
    val isTablet: Boolean,
    val scale: Float,
) {
    fun s(dp: Float): Dp = (dp * scale).dp
    fun sp(value: Float) = (value * scale).sp
}

private val RetroColorScheme = darkColorScheme(
    primary = RetroColors.Gold,
    onPrimary = RetroColors.BorderDark,
    secondary = RetroColors.Cyan,
    onSecondary = RetroColors.BorderDark,
    background = RetroColors.BgDeep,
    onBackground = RetroColors.TextLight,
    surface = RetroColors.PanelDark,
    onSurface = RetroColors.TextLight,
)

private val RetroTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
    ),
)

@Composable
fun CoinTossRetroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RetroColorScheme,
        typography = RetroTypography,
        content = content,
    )
}

fun Modifier.pixelBevel(
    backgroundColor: Color,
    topLeftHighlight: Color = RetroColors.BorderLight,
    bottomRightShadow: Color = RetroColors.BorderDark,
    borderWidth: Dp = 2.dp,
): Modifier = this
    .background(backgroundColor)
    .drawBehind {
        val bw = borderWidth.toPx()
        // Outer dark crisp outline
        drawRect(color = bottomRightShadow)
        // Inner background
        drawRect(
            color = backgroundColor,
            topLeft = Offset(bw, bw),
            size = Size(size.width - bw * 2f, size.height - bw * 2f),
        )
        // Top & left pixel highlight
        drawRect(
            color = topLeftHighlight,
            topLeft = Offset(bw, bw),
            size = Size(size.width - bw * 2f, bw),
        )
        drawRect(
            color = topLeftHighlight,
            topLeft = Offset(bw, bw),
            size = Size(bw, size.height - bw * 2f),
        )
        // Bottom & right inner shadow
        drawRect(
            color = bottomRightShadow.copy(alpha = 0.7f),
            topLeft = Offset(bw, size.height - bw * 2f),
            size = Size(size.width - bw * 2f, bw),
        )
        drawRect(
            color = bottomRightShadow.copy(alpha = 0.7f),
            topLeft = Offset(size.width - bw * 2f, bw),
            size = Size(bw, size.height - bw * 2f),
        )
    }

@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    backgroundColor: Color = RetroColors.PanelDark,
    highlightColor: Color = RetroColors.BorderLight,
    borderWidth: Dp = 2.dp,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .pixelBevel(
                backgroundColor = backgroundColor,
                topLeftHighlight = highlightColor,
                borderWidth = borderWidth,
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun PixelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundColor: Color = RetroColors.Emerald,
    highlightColor: Color = Color(0xFFBBF7D0),
    disabledBackground: Color = RetroColors.DisabledBg,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val bg = if (enabled) backgroundColor else disabledBackground
    val hi = if (enabled) highlightColor else RetroColors.DisabledBorder
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedActive = enabled && isPressed
    val scale by animateFloatAsState(
        targetValue = if (pressedActive) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "pixelBtnScale",
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (pressedActive) 2.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "pixelBtnOffset",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .offset(y = pressOffsetY)
            .pixelBevel(
                backgroundColor = bg,
                topLeftHighlight = if (pressedActive) RetroColors.BorderDark else hi,
                bottomRightShadow = if (pressedActive) hi.copy(alpha = 0.7f) else RetroColors.BorderDark,
                borderWidth = 2.dp,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun PixelIcon(
    bitmap: ImageBitmap,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
            filterQuality = FilterQuality.None,
        )
    }
}
