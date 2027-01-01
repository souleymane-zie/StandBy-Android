package com.standby.ios.ui.theme

import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

object StandByColors {
    val OledBlack = Color(0xFF000000)
    val SurfaceCard = Color(0xFF161618)
    val SurfaceElevated = Color(0xFF1C1C1E)
    val Divider = Color(0xFF2C2C2E)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFAEAEB2)
    val TextTertiary = Color(0xFF636366)
    val AppleRed = Color(0xFFFF453A)
    val AppleOrange = Color(0xFFFF9F0A)
    val AppleYellow = Color(0xFFFFD60A)
    val AppleGreen = Color(0xFF30D158)
    val AppleCyan = Color(0xFF64D2FF)
    val AppleBlue = Color(0xFF0A84FF)
    val AppleIndigo = Color(0xFF5E5CE6)
    val ApplePink = Color(0xFFFF375F)
}

private val StandByDarkColorScheme = darkColorScheme(
    primary = StandByColors.AppleOrange,
    secondary = StandByColors.AppleCyan,
    tertiary = StandByColors.AppleRed,
    background = StandByColors.OledBlack,
    surface = StandByColors.SurfaceCard,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = StandByColors.TextPrimary,
    onSurface = StandByColors.TextPrimary
)

@Composable
fun StandByTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StandByDarkColorScheme,
        content = content
    )
}

/**
 * Applies Apple iOS StandBy pure-red OLED Night Mode luminance matrix:
 * every pixel maps luminance solely into the Red channel with G=0, B=0.
 */
fun Modifier.nightModeRedFilter(enabled: Boolean): Modifier {
    if (!enabled) return this
    val matrix = ColorMatrix(
        floatArrayOf(
            0.299f * 0.94f, 0.587f * 0.94f, 0.114f * 0.94f, 0f, 0f,
            0f, 0f, 0f, 0f, 0f,
            0f, 0f, 0f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    val paint = Paint().apply {
        colorFilter = ColorFilter.colorMatrix(matrix)
    }
    return this.drawWithContent {
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
            drawContent()
            canvas.restore()
        }
    }
}

/**
 * Subtle periodic pixel shift (±6dp) to prevent OLED burn-in during overnight StandBy use.
 */
fun Modifier.oledBurnInShift(enabled: Boolean): Modifier = composed {
    if (!enabled) return@composed this
    val density = LocalDensity.current
    val maxPx = with(density) { 5.dp.roundToPx() }
    val positions = remember(maxPx) {
        listOf(
            IntOffset(0, 0),
            IntOffset(maxPx, 0),
            IntOffset(maxPx, maxPx),
            IntOffset(0, maxPx),
            IntOffset(-maxPx, maxPx),
            IntOffset(-maxPx, 0),
            IntOffset(-maxPx, -maxPx),
            IntOffset(0, -maxPx),
            IntOffset(maxPx, -maxPx)
        )
    }
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(enabled) {
        while (true) {
            delay(60_000L)
            step = (step + 1) % positions.size
        }
    }
    val offset by animateIntOffsetAsState(
        targetValue = positions[step],
        animationSpec = tween(durationMillis = 1600),
        label = "burnInShift"
    )
    this.offset { offset }
}
