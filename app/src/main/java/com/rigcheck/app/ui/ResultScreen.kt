package com.rigcheck.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rigcheck.app.data.AppVm
import com.rigcheck.app.data.Catalog
import com.rigcheck.app.data.Confidence
import com.rigcheck.app.data.FpsEngine
import com.rigcheck.app.data.Limiter
import com.rigcheck.app.data.verdictFor
import kotlin.math.roundToInt

@Composable
fun ResultScreen(vm: AppVm, gameId: String, onBack: () -> Unit) {
    val game = Catalog.game(gameId)
    if (game == null) {
        Column(Modifier.padding(16.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = C.Text) }
            Text("This game is no longer in the database.", color = C.Muted)
        }
        return
    }
    val pc = vm.activePc
    val q = vm.state.quality
    val r = vm.state.res
    val t = vm.state.thresholds
    val est = remember(game, pc, q, r) { vm.estimate(game) }
    val verdict = verdictFor(est.avg, t)
    val col = verdictColor(verdict)
    val expl = remember(est, pc) { FpsEngine.explain(est, pc) }
    val target = t.excellent.toDouble()
    val ups = remember(game, pc, q, r, t) { FpsEngine.upgrades(pc, game, q, r, target) }

    LaunchedEffect(gameId, pc.id, q, r) { vm.record(gameId, est) }

    val minG = Catalog.gpu(game.minGpu)?.name ?: "?"
    val minC = Catalog.cpu(game.minCpu)?.name ?: "?"
    val recG = Catalog.gpu(game.recGpu)?.name ?: "?"
    val recC = Catalog.cpu(game.recCpu)?.name ?: "?"

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = C.Text) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { vm.toggleSaved(game.id) }) {
                    Icon(
                        Icons.Filled.Star, contentDescription = "Save game",
                        tint = if (game.id in vm.state.saved) C.Amber else C.Muted
                    )
                }
                IconButton(onClick = { vm.toggleFavorite(game.id) }) {
                    Icon(
                        if (game.id in vm.state.favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (game.id in vm.state.favorites) C.Red else C.Muted
                    )
                }
            }
        }
        item {
            Column {
                Text(game.title, style = MaterialTheme.typography.headlineMedium, color = C.Text)
                Text("${game.year} · ${game.genre} · ${game.storageGb} GB", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item { SettingsChips(vm) }

        // ---- hero result ----
        item {
            RigCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VerdictChip(verdict)
                        Spacer(Modifier.width(8.dp))
                        Pill(est.confidence.label, if (est.confidence == Confidence.LOW) C.Amber else C.Muted)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("~${est.avgInt}", fontSize = 72.sp, fontWeight = FontWeight.Bold, color = col, letterSpacing = (-2).sp)
                        Spacer(Modifier.width(8.dp))
                        Text("FPS", fontSize = 20.sp, color = C.Muted, modifier = Modifier.padding(bottom = 14.dp))
                    }
                    Text(
                        "Expected range ${est.low.roundToInt()}–${est.high.roundToInt()} FPS · ${q.label} · ${r.label}",
                        color = C.Text, style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    RangeBar(est.low, est.high, est.avg, col, t.playable, t.excellent)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (est.avg >= t.playable) "Realistically playable on ${pc.name}."
                        else "Not realistically playable at these settings on ${pc.name}.",
                        color = C.Text, style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        item {
            RigCard {
                Column {
                    Text("ESTIMATE, NOT A MEASUREMENT", style = MaterialTheme.typography.labelSmall, color = C.Amber)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "RigCheck has no measured benchmark for this game on your hardware. The number is calculated from the publisher's " +
                            "minimum and recommended specs and relative CPU/GPU performance. Real results can differ, so never treat it as exact.",
                        style = MaterialTheme.typography.bodyMedium, color = C.Muted
                    )
                }
            }
        }

        // ---- bottleneck ----
        item {
            SectionTitle("Bottleneck")
            RigCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Main limit: ${est.limiter.label}", style = MaterialTheme.typography.titleMedium, color = C.Text)
                    LimitRow("Graphics (GPU)", est.gpuFps, est.limiter == Limiter.GPU)
                    LimitRow("Processor (CPU)", est.cpuFps, est.limiter == Limiter.CPU)
                    Text(expl, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                    est.notes.forEach {
                        Text("• $it", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                    }
                }
            }
        }

        // ---- upgrades ----
        item {
            SectionTitle("Upgrade ideas")
            RigCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ups.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = C.Green)
                            Spacer(Modifier.width(8.dp))
                            Text("Already above ${t.excellent} FPS here. Nothing needed.", color = C.Text)
                        }
                    } else {
                        Text("To reach about ${t.excellent} FPS:", color = C.Text, style = MaterialTheme.typography.bodyMedium)
                        ups.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = C.Muted) }
                    }
                }
            }
        }

        // ---- requirements ----
        item {
            SectionTitle("Published requirements")
            RigCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("MINIMUM", style = MaterialTheme.typography.labelSmall, color = C.Muted)
                        Text("GPU: $minG", color = C.Text, style = MaterialTheme.typography.bodyMedium)
                        Text("CPU: $minC", color = C.Text, style = MaterialTheme.typography.bodyMedium)
                        Text("RAM: ${game.minRam} GB", color = C.Text, style = MaterialTheme.typography.bodyMedium)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("RECOMMENDED", style = MaterialTheme.typography.labelSmall, color = C.Muted)
                        Text("GPU: $recG", color = C.Text, style = MaterialTheme.typography.bodyMedium)
                        Text("CPU: $recC", color = C.Text, style = MaterialTheme.typography.bodyMedium)
                        Text("RAM: ${game.recRam} GB", color = C.Text, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "Storage: ${game.storageGb} GB${if (game.ssdRec) " · SSD recommended" else ""}",
                        color = C.Text, style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Hardware tiers were entered by hand from publisher-style requirements and mapped to the closest known parts. They may not match the current store page.",
                        style = MaterialTheme.typography.bodySmall, color = C.Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun LimitRow(label: String, fps: Double, limiting: Boolean) {
    Column {
        Row {
            Text(label, color = if (limiting) C.Text else C.Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.weight(1f))
            Text("≈${fps.roundToInt()} FPS", color = if (limiting) C.Red else C.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(4.dp))
        FpsBar(fps, 144.0, if (limiting) C.Red else C.Line)
    }
}

/** Range bar on a 0-144 FPS scale with the estimated range highlighted and threshold ticks. */
@Composable
private fun RangeBar(low: Double, high: Double, avg: Double, color: androidx.compose.ui.graphics.Color, t30: Int, t60: Int) {
    val maxScale = 144.0
    fun f(v: Double) = (v / maxScale).coerceIn(0.0, 1.0).toFloat()
    Column {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(14.dp)) {
            val w = maxWidth
            Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50)).background(C.Surface2))
            Box(
                Modifier
                    .offset(x = w * f(low))
                    .width(w * (f(high) - f(low)).coerceAtLeast(0.01f))
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.45f))
            )
            Box(
                Modifier
                    .offset(x = w * f(avg) - 2.dp)
                    .width(4.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("0", style = MaterialTheme.typography.labelSmall, color = C.Muted)
            Spacer(Modifier.weight(1f))
            Text("$t30", style = MaterialTheme.typography.labelSmall, color = C.Muted)
            Spacer(Modifier.weight(1f))
            Text("$t60", style = MaterialTheme.typography.labelSmall, color = C.Muted)
            Spacer(Modifier.weight(1f))
            Text("144+", style = MaterialTheme.typography.labelSmall, color = C.Muted)
        }
    }
}
