package com.rigcheck.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rigcheck.app.data.AppVm
import com.rigcheck.app.data.Catalog
import com.rigcheck.app.data.PcConfig
import com.rigcheck.app.data.Quality
import com.rigcheck.app.data.Thresholds
import com.rigcheck.app.data.Verdict
import com.rigcheck.app.data.verdictFor
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun CompareScreen(vm: AppVm) {
    var mode by rememberSaveable { mutableStateOf("PCs") }
    var gameId by rememberSaveable { mutableStateOf(Catalog.games.firstOrNull { it.id == "cyberpunk2077" }?.id ?: Catalog.games.first().id) }
    var pickGame by remember { mutableStateOf(false) }
    var aId by rememberSaveable { mutableStateOf(vm.state.activePcId) }
    var bId by rememberSaveable { mutableStateOf(vm.state.pcs.getOrNull(1)?.id ?: vm.state.activePcId) }
    val game = Catalog.game(gameId) ?: Catalog.games.first()
    val t = vm.state.thresholds

    if (pickGame) {
        PickerDialog(
            title = "Game",
            options = Catalog.games.map { it.id to it.title },
            onPick = { gameId = it; pickGame = false },
            onDismiss = { pickGame = false }
        )
    }

    val pcA = vm.state.pcs.firstOrNull { it.id == aId } ?: vm.activePc
    val pcB = vm.state.pcs.firstOrNull { it.id == bId } ?: vm.activePc

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("Compare", "Two PCs, or one PC at different graphics settings.") }
        item { ChipRow(listOf("PCs", "Graphics settings"), mode, { it }, { mode = it }, scroll = false) }
        item {
            OutlinedButton(onClick = { pickGame = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Game: ${game.title}", color = C.Text)
            }
        }
        if (mode == "PCs") {
            item { SettingsChips(vm) }
            item {
                SectionTitle("PC A")
                ChipRow(vm.state.pcs, pcA, { it.name }, { aId = it.id })
            }
            item {
                SectionTitle("PC B")
                ChipRow(vm.state.pcs, pcB, { it.name }, { bId = it.id })
            }
            item {
                val ea = remember(pcA, game, vm.state.quality, vm.state.res) { vm.estimate(game, pcA) }
                val eb = remember(pcB, game, vm.state.quality, vm.state.res) { vm.estimate(game, pcB) }
                val scale = maxOf(ea.high, eb.high, 60.0)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompareCard(pcA, ea.avg, ea.low, ea.high, t, scale)
                    CompareCard(pcB, eb.avg, eb.low, eb.high, t, scale)
                    if (pcA.id == pcB.id) {
                        Text("Both slots use the same PC. Pick a different one for B.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                    } else {
                        val diff = eb.avg - ea.avg
                        val txt = when {
                            kotlin.math.abs(diff) < 3 -> "Estimated to perform about the same."
                            diff > 0 -> "${pcB.name} is estimated about ${diff.roundToInt()} FPS faster."
                            else -> "${pcA.name} is estimated about ${(-diff).roundToInt()} FPS faster."
                        }
                        Text(txt, color = C.Text, style = MaterialTheme.typography.bodyLarge)
                    }
                    Text("Calculated estimates, not measurements.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            item { Text("Resolution", color = C.Muted, style = MaterialTheme.typography.labelSmall) }
            item { ChipRow(com.rigcheck.app.data.Res.values().toList(), vm.state.res, { it.label }, { vm.setRes(it) }) }
            item { Text("PC: ${vm.activePc.name} (change it in My PC)", color = C.Muted, style = MaterialTheme.typography.bodySmall) }
            val rows = Quality.values().map { q -> q to vm.estimate(game, vm.activePc, q, vm.state.res) }
            val scale = maxOf(rows.maxOf { it.second.high }, 60.0)
            items(rows, key = { it.first.name }) { (q, e) ->
                val v = verdictFor(e.avg, t)
                RigCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q.label, style = MaterialTheme.typography.titleMedium, color = C.Text, modifier = Modifier.weight(1f))
                            Text("~${e.avgInt} FPS", color = verdictColor(v), style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(6.dp))
                        FpsBar(e.avg, scale, verdictColor(v))
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VerdictChip(v)
                            Spacer(Modifier.width(8.dp))
                            Text("range ${e.low.roundToInt()}–${e.high.roundToInt()}", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareCard(pc: PcConfig, avg: Double, low: Double, high: Double, t: Thresholds, scale: Double) {
    val v = verdictFor(avg, t)
    RigCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pc.name, style = MaterialTheme.typography.titleMedium, color = C.Text)
                    Text("${pc.cpuName} · ${pc.gpuName}", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                    Text(
                        "${pc.ramGb} GB ${if (pc.dualChannel) "dual" else "single"}-channel",
                        style = MaterialTheme.typography.bodySmall, color = C.Muted
                    )
                }
                Text("~${avg.roundToInt()}", style = MaterialTheme.typography.headlineMedium, color = verdictColor(v))
            }
            Spacer(Modifier.height(8.dp))
            FpsBar(avg, scale, verdictColor(v))
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                VerdictChip(v)
                Spacer(Modifier.width(8.dp))
                Text("range ${low.roundToInt()}–${high.roundToInt()} FPS", color = C.Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: AppVm) {
    val ctx = LocalContext.current
    val t = vm.state.thresholds
    var importMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val n = vm.importDatabase(text)
                importMsg = if (n > 0) "Imported $n lines. Lines that failed validation were skipped." else "No valid gpu|, cpu| or game| lines found."
            } catch (e: Exception) {
                importMsg = "Could not read that file."
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("Settings") }

        item {
            SectionTitle("Verdict thresholds")
            RigCard {
                Column {
                    Text("Minimum average FPS for each verdict.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                    ThresholdSlider("Excellent", t.excellent, 30f, 144f, Verdict.EXCELLENT) {
                        vm.setThresholds(t.copy(excellent = it.coerceAtLeast(t.playable + 1)))
                    }
                    ThresholdSlider("Playable", t.playable, 15f, 90f, Verdict.PLAYABLE) {
                        val p = it.coerceIn(t.struggling + 1, t.excellent - 1)
                        vm.setThresholds(t.copy(playable = p))
                    }
                    ThresholdSlider("Struggling", t.struggling, 5f, 60f, Verdict.STRUGGLING) {
                        vm.setThresholds(t.copy(struggling = it.coerceAtMost(t.playable - 1)))
                    }
                    Text("Below ${t.struggling} FPS: Not recommended.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { vm.setThresholds(Thresholds()) }) { Text("Reset to 60 / 30 / 20", color = C.Red) }
                }
            }
        }

        item {
            SectionTitle("Game database")
            RigCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${Catalog.games.size} games · ${Catalog.gpus.size} GPUs · ${Catalog.cpus.size} CPUs",
                        color = C.Text, style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Bundled data is entered by hand and approximate. It is not verified against store pages and contains no measured FPS. " +
                            "You can add or update entries by importing a text file in the same line format (gpu|, cpu|, game|). " +
                            "Imports are validated, and a game that references an unknown part is skipped.",
                        color = C.Muted, style = MaterialTheme.typography.bodySmall
                    )
                    if (Catalog.rejectedLines > 0) {
                        Text("${Catalog.rejectedLines} entries were skipped as invalid.", color = C.Amber, style = MaterialTheme.typography.bodySmall)
                    }
                    importMsg?.let { Text(it, color = C.Text, style = MaterialTheme.typography.bodySmall) }
                    OutlinedButton(onClick = { picker.launch(arrayOf("text/*", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Import database file", color = C.Text)
                    }
                    TextButton(onClick = { vm.resetDatabase(); importMsg = "Removed imported entries." }) {
                        Text("Remove imported entries", color = C.Muted)
                    }
                }
            }
        }

        item {
            SectionTitle("Compatibility history")
        }
        if (vm.state.history.isEmpty()) {
            item { Text("Games you check will be listed here.", color = C.Muted, style = MaterialTheme.typography.bodyMedium) }
        } else {
            val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            items(vm.state.history.take(30), key = { "${it.gameId}_${it.pcId}_${it.quality}_${it.res}" }) { h ->
                val g = Catalog.game(h.gameId)
                val pcName = vm.state.pcs.firstOrNull { it.id == h.pcId }?.name ?: "Deleted PC"
                RigCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(g?.title ?: h.gameId, color = C.Text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("~${h.fps} FPS", color = C.Text, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "${h.verdict} · $pcName · ${h.quality.label} ${h.res.label}",
                            color = C.Muted, style = MaterialTheme.typography.bodySmall
                        )
                        Text(fmt.format(Date(h.time)), color = C.Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            item { TextButton(onClick = { vm.clearHistory() }) { Text("Clear history", color = C.Red) } }
        }

        item {
            SectionTitle("About")
            RigCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Wordmark()
                    Text("Version 1.0 · works fully offline · no accounts, ads or tracking.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "How estimates work: each game's minimum and recommended hardware are used as reference points (about 30 FPS at 1080p Low and 60 FPS at 1080p High). " +
                            "Your CPU and GPU are placed relative to them, then adjusted for resolution, quality, RAM size, memory channels, integrated-graphics memory sharing and SSD. " +
                            "No real benchmark data is bundled, so every figure is a calculated estimate, labelled as such, and can be wrong by a wide margin.",
                        color = C.Muted, style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ThresholdSlider(label: String, value: Int, min: Float, max: Float, v: Verdict, onChange: (Int) -> Unit) {
    Column(Modifier.padding(top = 8.dp)) {
        Row {
            Text(label, color = verdictColor(v), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text("$value FPS", color = C.Text, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = min..max,
            colors = SliderDefaults.colors(thumbColor = verdictColor(v), activeTrackColor = verdictColor(v), inactiveTrackColor = C.Surface2)
        )
    }
}
