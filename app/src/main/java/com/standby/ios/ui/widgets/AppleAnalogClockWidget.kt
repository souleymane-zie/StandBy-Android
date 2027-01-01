package com.standby.ios.ui.widgets

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.standby.ios.data.model.AnalogDialStyle
import com.standby.ios.data.system.ClockGeometry
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val ROMAN_NUMERALS = listOf(
    "XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"
)

/**
 * High-fidelity Apple iOS StandBy Analog Clock matching the reference photo:
 * - Pure #000000 dial with 60 crisp perimeter ticks (brighter hour ticks, finer minute ticks)
 * - Upright white sans-serif numerals 1..12 optically centered using Paint bounds
 * - Two-part Apple sculpted white hour/minute hands (thin stem expanding into rounded pill blade)
 * - Ultra-slim orange (customizable) sweeping second hand with rear counterweight & hollow hub ring
 */
@Composable
fun AppleAnalogClockFace(
    epochMillis: Long,
    modifier: Modifier = Modifier,
    timeZone: TimeZone = TimeZone.getDefault(),
    dialStyle: AnalogDialStyle = AnalogDialStyle.CLASSIC_APPLE,
    secondHandColor: Color = Color(0xFFFF9F0A),
    smoothSweep: Boolean = true,
    showSubtleRim: Boolean = false
) {
    val numeralPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }
    val textBounds = remember { Rect() }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
        ) {
            val radius = min(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            if (showSubtleRim) {
                drawCircle(
                    color = Color(0xFF1C1C1E),
                    radius = radius * 0.995f,
                    center = center,
                    style = Stroke(width = radius * 0.012f)
                )
            }

            // 60 radial ticks around outer perimeter
            val outerTickRadius = radius * 0.97f
            for (i in 0 until 60) {
                val angleRad = (i * 6.0 - 90.0) * PI / 180.0
                val isHour = i % 5 == 0
                val isQuarter = i % 15 == 0

                if (dialStyle == AnalogDialStyle.MINIMAL_TICKS && !isHour) {
                    continue
                }

                val tickLen = when {
                    dialStyle == AnalogDialStyle.MINIMAL_TICKS && isQuarter -> radius * 0.115f
                    isHour -> radius * 0.088f
                    else -> radius * 0.056f
                }
                val tickWidth = when {
                    isQuarter && dialStyle == AnalogDialStyle.MINIMAL_TICKS -> radius * 0.022f
                    isHour -> radius * 0.016f
                    else -> radius * 0.009f
                }
                val tickColor = when {
                    isHour -> Color(0xFFF2F2F7)
                    dialStyle == AnalogDialStyle.CHRONO_CLEAN -> Color(0xFF8E8E93)
                    else -> Color(0xFF636366)
                }
                val innerR = outerTickRadius - tickLen
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()
                drawLine(
                    color = tickColor,
                    start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                    end = Offset(center.x + outerTickRadius * cosA, center.y + outerTickRadius * sinA),
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Butt
                )
            }

            // Chrono inner sub-ring accent
            if (dialStyle == AnalogDialStyle.CHRONO_CLEAN) {
                drawCircle(
                    color = Color(0xFF2C2C2E),
                    radius = radius * 0.62f,
                    center = center,
                    style = Stroke(width = radius * 0.008f)
                )
            }

            // Numerals
            if (dialStyle != AnalogDialStyle.MINIMAL_TICKS) {
                val numeralRadius = when (dialStyle) {
                    AnalogDialStyle.ROMAN_NOIR -> radius * 0.72f
                    AnalogDialStyle.CHRONO_CLEAN -> radius * 0.75f
                    else -> radius * 0.745f
                }
                numeralPaint.textSize = when (dialStyle) {
                    AnalogDialStyle.ROMAN_NOIR -> radius * 0.155f
                    AnalogDialStyle.CHRONO_CLEAN -> radius * 0.14f
                    else -> radius * 0.19f
                }
                numeralPaint.typeface = when (dialStyle) {
                    AnalogDialStyle.ROMAN_NOIR -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                    else -> Typeface.create("sans-serif", Typeface.NORMAL)
                }
                numeralPaint.letterSpacing = if (dialStyle == AnalogDialStyle.CLASSIC_APPLE) -0.02f else 0f

                drawIntoCanvas { canvas ->
                    for (idx in 0 until 12) {
                        val number = if (idx == 0) 12 else idx
                        val label = when (dialStyle) {
                            AnalogDialStyle.ROMAN_NOIR -> ROMAN_NUMERALS[idx]
                            AnalogDialStyle.CHRONO_CLEAN -> if (idx % 3 == 0) number.toString() else ""
                            else -> number.toString()
                        }
                        if (label.isEmpty()) continue

                        val angleRad = (idx * 30.0 - 90.0) * PI / 180.0
                        val x = center.x + (numeralRadius * cos(angleRad)).toFloat()
                        val y = center.y + (numeralRadius * sin(angleRad)).toFloat()
                        numeralPaint.getTextBounds(label, 0, label.length, textBounds)
                        canvas.nativeCanvas.drawText(
                            label,
                            x,
                            y - textBounds.exactCenterY(),
                            numeralPaint
                        )
                    }
                }
            }

            // Compute hand angles
            val angles = ClockGeometry.computeAnglesFromMillis(epochMillis, timeZone, smoothSweep)

            // Hour hand (Apple sculpted stem + pill blade)
            rotate(degrees = angles.hourDegrees, pivot = center) {
                val stemWidth = radius * 0.022f
                val bladeWidth = radius * 0.068f
                val stemEnd = center.y - radius * 0.14f
                val tipY = center.y - radius * 0.525f

                // Outer center white anchor ring
                drawLine(
                    color = Color.White,
                    start = center,
                    end = Offset(center.x, stemEnd),
                    strokeWidth = stemWidth,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(center.x - bladeWidth / 2f, tipY),
                    size = Size(bladeWidth, stemEnd - tipY + radius * 0.03f),
                    cornerRadius = CornerRadius(bladeWidth / 2f, bladeWidth / 2f)
                )
            }

            // Minute hand (longer Apple sculpted stem + pill blade)
            rotate(degrees = angles.minuteDegrees, pivot = center) {
                val stemWidth = radius * 0.020f
                val bladeWidth = radius * 0.056f
                val stemEnd = center.y - radius * 0.14f
                val tipY = center.y - radius * 0.855f

                drawLine(
                    color = Color.White,
                    start = center,
                    end = Offset(center.x, stemEnd),
                    strokeWidth = stemWidth,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(center.x - bladeWidth / 2f, tipY),
                    size = Size(bladeWidth, stemEnd - tipY + radius * 0.03f),
                    cornerRadius = CornerRadius(bladeWidth / 2f, bladeWidth / 2f)
                )
            }

            // Center white hub base behind second hand
            drawCircle(
                color = Color.White,
                radius = radius * 0.042f,
                center = center
            )

            // Second hand (slim vibrant Apple Orange with rear counterweight + hollow hub)
            rotate(degrees = angles.secondDegrees, pivot = center) {
                val handWidth = radius * 0.015f
                drawLine(
                    color = secondHandColor,
                    start = Offset(center.x, center.y + radius * 0.15f),
                    end = Offset(center.x, center.y - radius * 0.90f),
                    strokeWidth = handWidth,
                    cap = StrokeCap.Round
                )
            }

            // Hollow orange center pivot ring matching photo
            drawCircle(
                color = secondHandColor,
                radius = radius * 0.030f,
                center = center
            )
            drawCircle(
                color = Color.Black,
                radius = radius * 0.014f,
                center = center
            )
        }
    }
}

@Composable
fun AppleAnalogClockWidget(
    epochMillis: Long,
    dialStyle: AnalogDialStyle,
    secondHandColor: Color,
    smoothSweep: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        AppleAnalogClockFace(
            epochMillis = epochMillis,
            dialStyle = dialStyle,
            secondHandColor = secondHandColor,
            smoothSweep = smoothSweep,
            modifier = Modifier.fillMaxSize()
        )
    }
}
