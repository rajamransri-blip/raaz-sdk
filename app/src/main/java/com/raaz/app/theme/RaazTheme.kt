package com.raaz.app.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object RaazColors {
    val BgTop = Color(0xFF080416)
    val BgMid = Color(0xFF150A35)
    val BgBottom = Color(0xFF0A051D)

    val CardDark = Color(0xFF171033)
    val CardElevated = Color(0xFF201547)
    val CardTeal = Color(0xFF0D2832)

    val PurpleNeon = Color(0xFFA855F7)
    val VioletGlow = Color(0xFF7C3AED)
    val IndigoBorder = Color(0xFF5B4BDB)
    val CyanNeon = Color(0xFF38BDF8)
    val GreenNeon = Color(0xFF22C55E)
    val GreenSoft = Color(0xFF4ADE80)
    val RedNeon = Color(0xFFEF4444)
    val AmberNeon = Color(0xFFF59E0B)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFA5B4FC)
    val TextMuted = Color(0xFF94A3B8)
}

private val RaazDarkScheme = darkColorScheme(
    primary = RaazColors.PurpleNeon,
    secondary = RaazColors.CyanNeon,
    tertiary = RaazColors.GreenNeon,
    background = RaazColors.BgTop,
    surface = RaazColors.CardDark,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = RaazColors.TextPrimary,
    onSurface = RaazColors.TextPrimary
)

@Composable
fun RaazTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RaazDarkScheme,
        content = content
    )
}

@Composable
fun RaazBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        RaazColors.BgTop,
                        RaazColors.BgMid,
                        RaazColors.BgBottom
                    )
                )
            ),
        content = content
    )
}

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = RaazColors.PurpleNeon.copy(alpha = 0.55f),
    fillColors: List<Color> = listOf(
        RaazColors.CardElevated.copy(alpha = 0.92f),
        RaazColors.CardDark.copy(alpha = 0.96f)
    ),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(fillColors))
            .border(1.2.dp, borderColor, shape),
        content = content
    )
}

@Composable
fun RaazCrownIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft purple radial halo behind crown
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    RaazColors.PurpleNeon.copy(alpha = 0.45f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = Offset(w * 0.5f, h * 0.52f)
        )

        val crownPath = Path().apply {
            moveTo(w * 0.16f, h * 0.72f)
            lineTo(w * 0.12f, h * 0.34f)
            lineTo(w * 0.34f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.22f)
            lineTo(w * 0.66f, h * 0.52f)
            lineTo(w * 0.88f, h * 0.34f)
            lineTo(w * 0.84f, h * 0.72f)
            close()
        }

        drawPath(
            path = crownPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFE9D5FF),
                    RaazColors.PurpleNeon,
                    RaazColors.VioletGlow
                )
            )
        )
        drawPath(
            path = crownPath,
            color = Color(0xFFF3E8FF),
            style = Stroke(
                width = w * 0.035f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Crown jewels on tips
        listOf(
            Offset(w * 0.12f, h * 0.30f),
            Offset(w * 0.50f, h * 0.18f),
            Offset(w * 0.88f, h * 0.30f)
        ).forEach { pt ->
            drawCircle(color = RaazColors.CyanNeon, radius = w * 0.045f, center = pt)
        }

        // Crown base bar
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(RaazColors.PurpleNeon, RaazColors.CyanNeon, RaazColors.PurpleNeon)
            ),
            start = Offset(w * 0.17f, h * 0.81f),
            end = Offset(w * 0.83f, h * 0.81f),
            strokeWidth = h * 0.08f,
            cap = StrokeCap.Round
        )
    }
}
