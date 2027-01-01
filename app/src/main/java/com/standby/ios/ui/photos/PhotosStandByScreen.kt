package com.standby.ios.ui.photos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.standby.ios.R
import com.standby.ios.data.model.PhotoTheme
import com.standby.ios.data.model.StandBySettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotosStandByScreen(
    settings: StandBySettings,
    epochMillis: Long,
    hudVisible: Boolean,
    onTapScreen: () -> Unit,
    onLongPressPhotos: () -> Unit,
    onThemeChanged: (PhotoTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val themes = remember(settings.photoUris) {
        if (settings.photoUris.isNotEmpty()) PhotoTheme.entries
        else PhotoTheme.entries.filterNot { it == PhotoTheme.USER_GALLERY }
    }
    val pagerState = rememberPagerState(
        initialPage = themes.indexOf(settings.activePhotoTheme).coerceAtLeast(0),
        pageCount = { themes.size }
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { idx ->
            onThemeChanged(themes[idx])
        }
    }

    var galleryIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(settings.photoUris, settings.slideshowIntervalSeconds) {
        if (settings.photoUris.size > 1) {
            while (true) {
                delay(settings.slideshowIntervalSeconds * 1000L)
                galleryIndex = (galleryIndex + 1) % settings.photoUris.size
            }
        }
    }

    val kenBurns = rememberInfiniteTransition(label = "kenBurns")
    val zoom by kenBurns.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zoom"
    )

    val locale = Locale.getDefault()
    val timeStr = SimpleDateFormat(if (settings.use24Hour) "HH:mm" else "h:mm", locale)
        .format(Date(epochMillis))
    val dateStr = SimpleDateFormat("EEE d MMM", locale).format(Date(epochMillis))
        .replaceFirstChar { it.titlecase(locale) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapScreen,
                onLongClick = onLongPressPhotos
            )
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val theme = themes[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                    }
            ) {
                if (theme == PhotoTheme.USER_GALLERY && settings.photoUris.isNotEmpty()) {
                    val uri = settings.photoUris[galleryIndex % settings.photoUris.size]
                    Crossfade(targetState = uri, animationSpec = tween(900), label = "photoCrossfade") { currentUri ->
                        AsyncImage(
                            model = currentUri,
                            contentDescription = "StandBy Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    ProceduralScenicBackground(theme = theme)
                }
            }
        }

        // Subtle legibility scrim top-right for Apple clock overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x66000000), Color.Transparent),
                        center = Offset(1600f, 120f),
                        radius = 800f
                    )
                )
        )

        // Apple StandBy clock overlay with iOS 27 customizable position
        val pos = settings.photoClockPosition
        if (pos != com.standby.ios.data.model.PhotoClockPosition.HIDDEN) {
            val align = when (pos) {
                com.standby.ios.data.model.PhotoClockPosition.TOP_LEFT -> Alignment.TopStart
                com.standby.ios.data.model.PhotoClockPosition.CENTER -> Alignment.Center
                else -> Alignment.TopEnd
            }
            val horizAlign = when (pos) {
                com.standby.ios.data.model.PhotoClockPosition.TOP_LEFT -> Alignment.Start
                com.standby.ios.data.model.PhotoClockPosition.CENTER -> Alignment.CenterHorizontally
                else -> Alignment.End
            }
            Column(
                modifier = Modifier
                    .align(align)
                    .padding(horizontal = 34.dp, vertical = 24.dp),
                horizontalAlignment = horizAlign
            ) {
                Text(
                    text = dateStr.uppercase(locale),
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 2f), 8f)
                    )
                )
                Text(
                    text = timeStr,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = if (pos == com.standby.ios.data.model.PhotoClockPosition.CENTER) 92.sp else 72.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2).sp,
                        fontFeatureSettings = "tnum",
                        shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 4f), 16f)
                    )
                )
            }
        }

        // Bottom-left caption on tap
        val activeTheme = themes[pagerState.currentPage]
        val themeLabel = when (activeTheme) {
            PhotoTheme.USER_GALLERY -> stringResource(R.string.photo_gallery)
            PhotoTheme.FEATURED_NATURE -> stringResource(R.string.photo_nature)
            PhotoTheme.SUNSET_HORIZON -> stringResource(R.string.photo_sunset)
            PhotoTheme.NORTHERN_AURORA -> stringResource(R.string.photo_aurora)
            PhotoTheme.MIDNIGHT_MINIMAL -> stringResource(R.string.photo_midnight)
        }
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 34.dp, bottom = 28.dp)
        ) {
            Text(
                text = themeLabel,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 8f))
            )
        }
    }
}

@Composable
private fun ProceduralScenicBackground(theme: PhotoTheme) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (theme) {
            PhotoTheme.FEATURED_NATURE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0A1628), Color(0xFF1B3A5C), Color(0xFF4D6B7D), Color(0xFFDF9B6D))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xAAFFE29F), Color.Transparent),
                        center = Offset(w * 0.35f, h * 0.56f),
                        radius = w * 0.3f
                    ),
                    radius = w * 0.3f,
                    center = Offset(w * 0.35f, h * 0.56f)
                )
                drawMountainLayer(w, h, base = 0.56f, amp = 0.14f, freq = 2.6f, color = Color(0xFF1D3247))
                drawMountainLayer(w, h, base = 0.68f, amp = 0.11f, freq = 3.2f, color = Color(0xFF12202E))
                drawMountainLayer(w, h, base = 0.80f, amp = 0.08f, freq = 4.1f, color = Color(0xFF091017))
            }
            PhotoTheme.SUNSET_HORIZON -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF1F0A2B), Color(0xFF6B1E4E), Color(0xFFD84A3A), Color(0xFFFFB74D))
                    )
                )
                drawCircle(
                    color = Color(0xFFFFE082).copy(alpha = 0.82f),
                    radius = h * 0.17f,
                    center = Offset(w * 0.38f, h * 0.60f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF2E1226), Color(0xFF0F0610)),
                        startY = h * 0.62f,
                        endY = h
                    ),
                    topLeft = Offset(0f, h * 0.62f),
                    size = androidx.compose.ui.geometry.Size(w, h * 0.38f)
                )
            }
            PhotoTheme.NORTHERN_AURORA -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF030712), Color(0xFF071A2E), Color(0xFF052E2B))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x6630D158), Color.Transparent),
                        center = Offset(w * 0.3f, h * 0.35f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(w * 0.3f, h * 0.35f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x555E5CE6), Color.Transparent),
                        center = Offset(w * 0.72f, h * 0.3f),
                        radius = w * 0.42f
                    ),
                    radius = w * 0.42f,
                    center = Offset(w * 0.72f, h * 0.3f)
                )
                drawMountainLayer(w, h, base = 0.76f, amp = 0.10f, freq = 3.0f, color = Color(0xFF04090F))
            }
            else -> {
                drawRect(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF000000), Color(0xFF14182B), Color(0xFF000000))
                    )
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMountainLayer(
    w: Float,
    h: Float,
    base: Float,
    amp: Float,
    freq: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(0f, h)
        val steps = 40
        for (i in 0..steps) {
            val x = w * i / steps
            val t = i.toFloat() / steps * freq
            val y = h * (base - amp * (sin(t * 2.2f) * 0.55f + sin(t * 5.3f) * 0.35f).toFloat())
            lineTo(x, y)
        }
        lineTo(w, h)
        close()
    }
    drawPath(path, color = color)
}
