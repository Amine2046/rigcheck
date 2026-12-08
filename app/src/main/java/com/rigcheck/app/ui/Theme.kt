package com.rigcheck.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rigcheck.app.data.Verdict

object C {
    val Bg = Color(0xFF0A0A0B)
    val Surface = Color(0xFF141416)
    val Surface2 = Color(0xFF1D1D20)
    val Line = Color(0xFF2A2A2E)
    val Red = Color(0xFFE5383B)
    val RedDim = Color(0xFF3A1416)
    val Text = Color(0xFFEDEDED)
    val Muted = Color(0xFF9A9AA2)
    val Green = Color(0xFF3DDC84)
    val Amber = Color(0xFFF5B83D)
    val Orange = Color(0xFFFF7A3D)
}

fun verdictColor(v: Verdict): Color = when (v) {
    Verdict.EXCELLENT -> C.Green
    Verdict.PLAYABLE -> C.Amber
    Verdict.STRUGGLING -> C.Orange
    Verdict.NOT_RECOMMENDED -> C.Red
}

private val RigTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.6.sp)
)

@Composable
fun RigTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = C.Red,
        onPrimary = Color.White,
        secondary = C.Red,
        background = C.Bg,
        onBackground = C.Text,
        surface = C.Surface,
        onSurface = C.Text,
        surfaceVariant = C.Surface2,
        onSurfaceVariant = C.Muted,
        secondaryContainer = C.RedDim,
        onSecondaryContainer = C.Text,
        outline = C.Line,
        outlineVariant = C.Line
    )
    MaterialTheme(colorScheme = scheme, typography = RigTypography, content = content)
}
