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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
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

private val ARABIC_INDIC_NUMERALS = listOf(
    "١٢", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "١٠", "١١"
)

/**
 * High-fidelity Apple StandBy Analog Clock supporting all 6 official Apple Watch/StandBy dial styles:
 * - CLASSIC_APPLE (exact reference photo 1..12)
 * - CALIFORNIA (inverted triangle at 12, Roman X/XI/I/II, pills at 3/6/9, Arabic 4/5/7/8)
 * - ROMAN_NOIR (full serif I..XII)
 * - MINIMAL_TICKS (pill hour markers, no numerals)
 * - CHRONO_CLEAN (12/3/6/9 + inner chrono ring)
 * - ARABIC_INDIC (١..١٢)
 * Plus iOS 27 Light / Dark Appearance support.
 */
@Composable
fun AppleAnalogClockFace(
    epochMillis: Long,
    modifier: Modifier = Modifier,
    timeZone: TimeZone = TimeZone.getDefault(),
    dialStyle: AnalogDialStyle = AnalogDialStyle.CLASSIC_APPLE,
    secondHandColor: Color = Color(0xFFFF9F0A),
    smoothSweep: Boolean = true,
    showSubtleRim: Boolean = false,
    lightAppearance: Boolean = false
) {
    val numeralPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }
    val textBounds = remember { Rect() }

    val faceBg = if (lightAppearance) Color(0xFFF5F5F7) else Color.Black
    val handColor = if (lightAppearance) Color(0xFF1C1C1E) else Color.White
    val majorTickColor = if (lightAppearance) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val minorTickColor = if (lightAppearance) Color(0xFF8E8E93) else Color(0xFF636366)
    val rimColor = if (lightAppearance) Color(0xFFD1D1D6) else Color(0xFF1C1C1E)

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

            if (lightAppearance || showSubtleRim) {
                drawCircle(
                    color = faceBg,
                    radius = radius * 0.99f,
                    center = center
                )
            }
            if (showSubtleRim || lightAppearance) {
                drawCircle(
                    color = rimColor,
                    radius = radius * 0.992f,
                    center = center,
                    style = Stroke(width = radius * 0.014f)
                )
            }

            // 60 radial ticks around outer perimeter
            val outerTickRadius = radius * 0.96f
            for (i in 0 until 60) {
                val angleRad = (i * 6.0 - 90.0) * PI / 180.0
                val isHour = i % 5 == 0
                val isQuarter = i % 15 == 0

                if (dialStyle == AnalogDialStyle.MINIMAL_TICKS && !isHour) continue

                val tickLen = when {
                    dialStyle == AnalogDialStyle.MINIMAL_TICKS && isQuarter -> radius * 0.13f
                    isHour -> radius * 0.088f
                    else -> radius * 0.056f
                }
                val tickWidth = when {
                    isQuarter && dialStyle == AnalogDialStyle.MINIMAL_TICKS -> radius * 0.026f
                    isHour -> radius * 0.017f
                    else -> radius * 0.009f
                }
                val tickColor = when {
                    isHour -> majorTickColor
                    dialStyle == AnalogDialStyle.CHRONO_CLEAN -> majorTickColor.copy(alpha = 0.6f)
                    else -> minorTickColor
                }
                val innerR = outerTickRadius - tickLen
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()
                drawLine(
                    color = tickColor,
                    start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                    end = Offset(center.x + outerTickRadius * cosA, center.y + outerTickRadius * sinA),
                    strokeWidth = tickWidth,
                    cap = if (dialStyle == AnalogDialStyle.MINIMAL_TICKS) StrokeCap.Round else StrokeCap.Butt
                )
            }

            // Chrono inner sub-ring accent
            if (dialStyle == AnalogDialStyle.CHRONO_CLEAN) {
                drawCircle(
                    color = if (lightAppearance) Color(0xFFD1D1D6) else Color(0xFF2C2C2E),
                    radius = radius * 0.62f,
                    center = center,
                    style = Stroke(width = radius * 0.009f)
                )
            }

            // California dial special markers (triangle at 12, horizontal/vertical pills at 3, 6, 9)
            if (dialStyle == AnalogDialStyle.CALIFORNIA) {
                val triTopY = center.y - radius * 0.81f
                val triBotY = center.y - radius * 0.64f
                val triHalfW = radius * 0.095f
                val triPath = Path().apply {
                    moveTo(center.x - triHalfW, triTopY)
                    lineTo(center.x + triHalfW, triTopY)
                    lineTo(center.x, triBotY)
                    close()
                }
                drawPath(triPath, color = handColor)

                val pillLen = radius * 0.14f
                val pillThick = radius * 0.044f
                // 3 o'clock pill
                drawRoundRect(
                    color = handColor,
                    topLeft = Offset(center.x + radius * 0.66f, center.y - pillThick / 2f),
                    size = Size(pillLen, pillThick),
                    cornerRadius = CornerRadius(pillThick / 2f)
                )
                // 9 o'clock pill
                drawRoundRect(
                    color = handColor,
                    topLeft = Offset(center.x - radius * 0.66f - pillLen, center.y - pillThick / 2f),
                    size = Size(pillLen, pillThick),
                    cornerRadius = CornerRadius(pillThick / 2f)
                )
                // 6 o'clock pill
                drawRoundRect(
                    color = handColor,
                    topLeft = Offset(center.x - pillThick / 2f, center.y + radius * 0.66f),
                    size = Size(pillThick, pillLen),
                    cornerRadius = CornerRadius(pillThick / 2f)
                )
            }

            // Numerals
            if (dialStyle != AnalogDialStyle.MINIMAL_TICKS) {
                val numeralRadius = when (dialStyle) {
                    AnalogDialStyle.ROMAN_NOIR -> radius * 0.72f
                    AnalogDialStyle.CALIFORNIA -> radius * 0.725f
                    AnalogDialStyle.CHRONO_CLEAN -> radius * 0.75f
                    else -> radius * 0.745f
                }
                numeralPaint.color = handColor.toArgb()
                numeralPaint.textSize = when (dialStyle) {
                    AnalogDialStyle.ROMAN_NOIR -> radius * 0.15f
                    AnalogDialStyle.CALIFORNIA -> radius * 0.165f
                    AnalogDialStyle.CHRONO_CLEAN -> radius * 0.145f
                    AnalogDialStyle.ARABIC_INDIC -> radius * 0.185f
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
                            AnalogDialStyle.ARABIC_INDIC -> ARABIC_INDIC_NUMERALS[idx]
                            AnalogDialStyle.CHRONO_CLEAN -> if (idx % 3 == 0) number.toString() else ""
                            AnalogDialStyle.CALIFORNIA -> when (idx) {
                                1, 2, 10, 11 -> ROMAN_NUMERALS[idx]
                                4, 5, 7, 8 -> idx.toString()
                                else -> "" // 0, 3, 6, 9 are triangle/pills
                            }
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

                drawLine(
                    color = handColor,
                    start = center,
                    end = Offset(center.x, stemEnd),
                    strokeWidth = stemWidth,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = handColor,
                    topLeft = Offset(center.x - bladeWidth / 2f, tipY),
                    size = Size(bladeWidth, stemEnd - tipY + radius * 0.03f),
                    cornerRadius = CornerRadius(bladeWidth / 2f, bladeWidth / 2f)
                )
            }

            // Minute hand
            rotate(degrees = angles.minuteDegrees, pivot = center) {
                val stemWidth = radius * 0.020f
                val bladeWidth = radius * 0.056f
                val stemEnd = center.y - radius * 0.14f
                val tipY = center.y - radius * 0.855f

                drawLine(
                    color = handColor,
                    start = center,
                    end = Offset(center.x, stemEnd),
                    strokeWidth = stemWidth,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = handColor,
                    topLeft = Offset(center.x - bladeWidth / 2f, tipY),
                    size = Size(bladeWidth, stemEnd - tipY + radius * 0.03f),
                    cornerRadius = CornerRadius(bladeWidth / 2f, bladeWidth / 2f)
                )
            }

            // Center hub base behind second hand
            drawCircle(
                color = handColor,
                radius = radius * 0.042f,
                center = center
            )

            // Second hand (slim vibrant Apple Orange with rear counterweight)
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

            // Hollow accent center pivot ring matching photo
            drawCircle(
                color = secondHandColor,
                radius = radius * 0.030f,
                center = center
            )
            drawCircle(
                color = faceBg,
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
    lightAppearance: Boolean = false,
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
            lightAppearance = lightAppearance,
            modifier = Modifier.fillMaxSize()
        )
    }
}
