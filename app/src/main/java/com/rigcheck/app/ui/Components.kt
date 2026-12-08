package com.rigcheck.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rigcheck.app.data.Verdict

@Composable
fun RigLogo(size: Dp = 40.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        drawRoundRect(
            color = C.Surface2,
            size = Size(s, s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.26f, s * 0.26f)
        )
        val stroke = s * 0.085f
        val pad = s * 0.24f
        drawArc(
            color = C.Red,
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(s - 2 * pad, s - 2 * pad),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val p = Path().apply {
            moveTo(s * 0.38f, s * 0.52f)
            lineTo(s * 0.47f, s * 0.61f)
            lineTo(s * 0.64f, s * 0.40f)
        }
        drawPath(p, color = C.Text, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RigLogo(38.dp)
        Spacer(Modifier.width(10.dp))
        Text("Rig", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = C.Text)
        Text("Check", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = C.Red)
    }
}

@Composable
fun RigCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val base = modifier.fillMaxWidth().clip(shape)
    val m = if (onClick != null) base.clickable { onClick() } else base
    Surface(
        modifier = m,
        shape = shape,
        color = C.Surface,
        border = BorderStroke(1.dp, C.Line)
    ) {
        Box(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier.padding(top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelSmall,
        color = C.Muted
    )
}

@Composable
fun VerdictChip(v: Verdict) {
    val col = verdictColor(v)
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(col.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(v.label, color = col, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun Pill(text: String, color: Color = C.Muted) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(C.Surface2)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun <T> ChipRow(
    items: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    scroll: Boolean = true
) {
    val mod = if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier
    Row(mod, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(label(item)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = C.RedDim,
                    selectedLabelColor = C.Text,
                    containerColor = C.Surface,
                    labelColor = C.Muted
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = item == selected,
                    borderColor = C.Line,
                    selectedBorderColor = C.Red
                )
            )
        }
    }
}

/** Horizontal bar used for FPS comparisons. value and max are in FPS. */
@Composable
fun FpsBar(value: Double, max: Double, color: Color, modifier: Modifier = Modifier) {
    val frac = (value / max).coerceIn(0.02, 1.0).toFloat()
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(C.Surface2)
    ) {
        Box(
            Modifier
                .fillMaxWidth(frac)
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
fun LabeledValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = C.Muted)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = C.Text)
    }
}

@Composable
fun ScreenTitle(text: String, sub: String? = null) {
    Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
        Text(text, style = MaterialTheme.typography.headlineMedium, color = C.Text)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
    }
}
