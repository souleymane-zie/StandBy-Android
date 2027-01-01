package com.standby.ios.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.standby.ios.R
import com.standby.ios.data.model.AnalogDialStyle
import com.standby.ios.data.model.BatteryStatus
import com.standby.ios.data.model.ClockAccentColor
import com.standby.ios.data.model.ClockStyle
import com.standby.ios.data.model.MediaPlaybackState
import com.standby.ios.data.model.StandByNotification
import com.standby.ios.data.model.TimerState
import com.standby.ios.data.model.WidgetType
import com.standby.ios.ui.theme.StandByColors
import java.util.Locale

@Composable
fun widgetLabel(type: WidgetType): String = when (type) {
    WidgetType.ANALOG_CLOCK -> stringResource(R.string.widget_analog_clock)
    WidgetType.DIGITAL_CLOCK -> stringResource(R.string.widget_digital_clock)
    WidgetType.WEATHER_CURRENT -> stringResource(R.string.widget_weather_current)
    WidgetType.WEATHER_HOURLY -> stringResource(R.string.widget_weather_hourly)
    WidgetType.CALENDAR -> stringResource(R.string.widget_calendar)
    WidgetType.REMINDERS -> stringResource(R.string.widget_reminders)
    WidgetType.BATTERY -> stringResource(R.string.widget_battery)
    WidgetType.MUSIC -> stringResource(R.string.widget_music)
    WidgetType.TIMER -> stringResource(R.string.widget_timer)
    WidgetType.WORLD_CLOCK -> stringResource(R.string.widget_world_clock)
    WidgetType.DATE_TILE -> stringResource(R.string.widget_date_tile)
    WidgetType.STOCKS -> stringResource(R.string.widget_stocks)
}

@Composable
fun LiveActivityPill(
    timer: TimerState,
    media: MediaPlaybackState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = timer.isRunning || media.isPlaying
    AnimatedVisibility(
        visible = active,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xE61C1C1E))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (timer.isRunning) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = StandByColors.AppleOrange,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = String.format(
                        Locale.US, "%02d:%02d",
                        timer.remainingSeconds / 60,
                        timer.remainingSeconds % 60
                    ),
                    color = StandByColors.AppleOrange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            } else if (media.isPlaying) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = StandByColors.ApplePink,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = media.title.ifBlank { stringResource(R.string.widget_music) },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ExpandedLiveActivityOverlay(
    visible: Boolean,
    timer: TimerState,
    media: MediaPlaybackState,
    onTimerToggle: () -> Unit,
    onTimerReset: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE6000000))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(460.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(StandByColors.SurfaceElevated)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(32.dp))
                    .clickable(enabled = false) {}
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (timer.isRunning || timer.isFinished) {
                    Text(
                        text = stringResource(R.string.timer_label).uppercase(Locale.getDefault()),
                        color = StandByColors.AppleOrange,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = if (timer.isFinished) stringResource(R.string.timer_done)
                        else String.format(
                            Locale.US, "%02d:%02d",
                            timer.remainingSeconds / 60, timer.remainingSeconds % 60
                        ),
                        color = Color.White,
                        fontSize = 84.sp,
                        fontWeight = FontWeight.Light,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        IconButton(
                            onClick = onTimerToggle,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(StandByColors.AppleOrange)
                        ) {
                            Icon(
                                imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        IconButton(
                            onClick = onTimerReset,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = StandByColors.ApplePink,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = media.title.ifBlank { stringResource(R.string.music_not_playing) },
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = media.artist,
                        color = StandByColors.TextSecondary,
                        fontSize = 16.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        IconButton(
                            onClick = onMediaPlayPause,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        ) {
                            Icon(
                                imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.Black
                            )
                        }
                        IconButton(
                            onClick = onMediaNext,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MagSafeChargingSplash(
    visible: Boolean,
    battery: BatteryStatus
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.85f),
        exit = fadeOut(tween(500)) + scaleOut(targetScale = 1.08f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE8000000)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    val inset = stroke / 2f
                    drawArc(
                        color = StandByColors.AppleGreen.copy(alpha = 0.22f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = StandByColors.AppleGreen,
                        startAngle = -90f,
                        sweepAngle = 360f * (battery.level / 100f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = StandByColors.AppleGreen,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = "${battery.level}%",
                        color = Color.White,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Light,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationPreviewBanner(
    notification: StandByNotification?,
    tapToPreviewOnly: Boolean,
    onReveal: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = notification != null,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut()
    ) {
        val n = notification ?: return@AnimatedVisibility
        val isHidden = tapToPreviewOnly && !n.revealed
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xDC000000))
                .clickable { if (isHidden) onReveal() else onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(500.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(StandByColors.SurfaceElevated)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(30.dp))
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(StandByColors.AppleGreen.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = StandByColors.AppleGreen,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = n.appName.uppercase(Locale.getDefault()),
                    color = StandByColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                if (isHidden) {
                    Text(
                        text = stringResource(R.string.tap_to_preview),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = n.title,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = n.text,
                        color = StandByColors.TextSecondary,
                        fontSize = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = StandByColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun clockStyleLabel(style: ClockStyle): String = when (style) {
    ClockStyle.DIGITAL -> stringResource(R.string.clock_digital)
    ClockStyle.ANALOG -> stringResource(R.string.clock_analog)
    ClockStyle.WORLD -> stringResource(R.string.clock_world)
    ClockStyle.SOLAR -> stringResource(R.string.clock_solar)
    ClockStyle.FLOAT -> stringResource(R.string.clock_float)
    ClockStyle.MINIMAL_MONO -> stringResource(R.string.clock_minimal_mono)
    ClockStyle.LIQUID_GLASS -> stringResource(R.string.clock_liquid_glass)
    ClockStyle.NUMERALS_DUO -> stringResource(R.string.clock_numerals_duo)
    ClockStyle.METROPOLITAN -> stringResource(R.string.clock_metropolitan)
    ClockStyle.FLIP -> stringResource(R.string.clock_flip)
}

@Composable
fun analogDialLabel(dial: AnalogDialStyle): String = when (dial) {
    AnalogDialStyle.CLASSIC_APPLE -> stringResource(R.string.dial_classic)
    AnalogDialStyle.CALIFORNIA -> stringResource(R.string.dial_california)
    AnalogDialStyle.ROMAN_NOIR -> stringResource(R.string.dial_roman)
    AnalogDialStyle.MINIMAL_TICKS -> stringResource(R.string.dial_minimal)
    AnalogDialStyle.CHRONO_CLEAN -> stringResource(R.string.dial_chrono)
    AnalogDialStyle.ARABIC_INDIC -> stringResource(R.string.dial_arabic_indic)
}

@Composable
fun ClockCustomizationBar(
    style: ClockStyle,
    currentAccent: ClockAccentColor,
    analogDialStyle: AnalogDialStyle,
    analogLightAppearance: Boolean,
    liquidGlassVariant: com.standby.ios.data.model.LiquidGlassVariant,
    onSelectColor: (ClockAccentColor) -> Unit,
    onSelectDial: (AnalogDialStyle) -> Unit,
    onSelectAnalogLight: (Boolean) -> Unit,
    onSelectLiquidGlassVariant: (com.standby.ios.data.model.LiquidGlassVariant) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xE6141416))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${clockStyleLabel(style)}  •  ${stringResource(R.string.color_label)}",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = CircleShape
            ) {
                Text(stringResource(R.string.done), fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ClockAccentColor.entries.forEach { color ->
                val selected = color == currentAccent
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color.primary)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(color) }
                )
            }
        }

        if (style == ClockStyle.ANALOG) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnalogDialStyle.entries.forEach { dial ->
                    val selected = dial == analogDialStyle
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.12f))
                            .clickable { onSelectDial(dial) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = analogDialLabel(dial),
                            color = if (selected) Color.Black else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (!analogLightAppearance) StandByColors.AppleOrange else Color.White.copy(alpha = 0.12f))
                        .clickable { onSelectAnalogLight(!analogLightAppearance) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (analogLightAppearance) stringResource(R.string.appearance_light)
                        else stringResource(R.string.appearance_dark),
                        color = if (!analogLightAppearance) Color.Black else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (style == ClockStyle.LIQUID_GLASS) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.standby.ios.data.model.LiquidGlassVariant.entries.forEach { v ->
                    val selected = v == liquidGlassVariant
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.12f))
                            .clickable { onSelectLiquidGlassVariant(v) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (v == com.standby.ios.data.model.LiquidGlassVariant.CLEAR)
                                stringResource(R.string.glass_clear) else stringResource(R.string.glass_tinted),
                            color = if (selected) Color.Black else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StackEditorOverlay(
    title: String,
    stack: List<WidgetType>,
    smartRotate: Boolean,
    analogDialStyle: AnalogDialStyle,
    analogSecondColor: ClockAccentColor,
    onToggleSmartRotate: (Boolean) -> Unit,
    onUpdateStack: (List<WidgetType>) -> Unit,
    onSelectDialStyle: (AnalogDialStyle) -> Unit,
    onSelectSecondColor: (ClockAccentColor) -> Unit,
    onAddReminder: (String) -> Unit,
    onClose: () -> Unit
) {
    var reminderDraft by remember { mutableStateOf("") }
    val available = WidgetType.entries.filterNot { it in stack }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEB000000))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .clip(RoundedCornerShape(28.dp))
                .background(StandByColors.SurfaceElevated)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    shape = CircleShape
                ) {
                    Text(stringResource(R.string.done), fontWeight = FontWeight.Bold)
                }
            }

            // Smart Rotate switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StandByColors.SurfaceCard)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.smart_rotate), color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.smart_rotate_desc), color = StandByColors.TextSecondary, fontSize = 12.sp)
                }
                Switch(
                    checked = smartRotate,
                    onCheckedChange = onToggleSmartRotate,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StandByColors.AppleGreen)
                )
            }

            // Active widgets reorder/remove
            stack.forEachIndexed { idx, w ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StandByColors.SurfaceCard)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(widgetLabel(w), color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Row {
                        IconButton(
                            enabled = idx > 0,
                            onClick = {
                                val copy = stack.toMutableList()
                                val item = copy.removeAt(idx)
                                copy.add(idx - 1, item)
                                onUpdateStack(copy)
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, null, tint = if (idx > 0) Color.White else StandByColors.TextTertiary)
                        }
                        IconButton(
                            enabled = idx < stack.lastIndex,
                            onClick = {
                                val copy = stack.toMutableList()
                                val item = copy.removeAt(idx)
                                copy.add(idx + 1, item)
                                onUpdateStack(copy)
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, null, tint = if (idx < stack.lastIndex) Color.White else StandByColors.TextTertiary)
                        }
                        IconButton(
                            enabled = stack.size > 1,
                            onClick = {
                                onUpdateStack(stack.filterIndexed { i, _ -> i != idx })
                            }
                        ) {
                            Icon(Icons.Rounded.Delete, null, tint = if (stack.size > 1) StandByColors.AppleRed else StandByColors.TextTertiary)
                        }
                    }
                }
            }

            // Add widgets
            if (available.isNotEmpty()) {
                Text(stringResource(R.string.add_widget), color = StandByColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    available.forEach { w ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { onUpdateStack(stack + w) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = StandByColors.AppleGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(widgetLabel(w), color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Quick Analog dial & second hand customization if present
            if (WidgetType.ANALOG_CLOCK in stack) {
                Text(stringResource(R.string.dial_style_label), color = StandByColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalogDialStyle.entries.forEach { dial ->
                        val selected = dial == analogDialStyle
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) Color.White else Color.White.copy(alpha = 0.12f))
                                .clickable { onSelectDialStyle(dial) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(analogDialLabel(dial), color = if (selected) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClockAccentColor.entries.take(7).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c.primary)
                                .border(if (c == analogSecondColor) 2.5.dp else 1.dp, Color.White, CircleShape)
                                .clickable { onSelectSecondColor(c) }
                        )
                    }
                }
            }

            // Quick reminder add if Reminders in stack
            if (WidgetType.REMINDERS in stack) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reminderDraft,
                        onValueChange = { reminderDraft = it },
                        placeholder = { Text(stringResource(R.string.reminders_add_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddReminder(reminderDraft)
                            reminderDraft = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StandByColors.AppleBlue)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White)
                    }
                }
            }
        }
    }
}
