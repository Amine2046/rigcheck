package com.rigcheck.app.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rigcheck.app.data.AppVm
import com.rigcheck.app.data.Catalog
import com.rigcheck.app.data.Game
import com.rigcheck.app.data.Quality
import com.rigcheck.app.data.Res
import com.rigcheck.app.data.Verdict
import com.rigcheck.app.data.verdictFor

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = C.Muted) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = C.Muted) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                TextButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = C.Muted)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = C.Red,
            unfocusedBorderColor = C.Line,
            focusedContainerColor = C.Surface,
            unfocusedContainerColor = C.Surface,
            cursorColor = C.Red,
            focusedTextColor = C.Text,
            unfocusedTextColor = C.Text
        )
    )
}

/** Quality + resolution selectors, shared by several screens. */
@Composable
fun SettingsChips(vm: AppVm) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ChipRow(Quality.values().toList(), vm.state.quality, { it.label }, { vm.setQuality(it) })
        ChipRow(Res.values().toList(), vm.state.res, { it.label }, { vm.setRes(it) })
    }
}

@Composable
fun GameRow(vm: AppVm, game: Game, onClick: () -> Unit) {
    val est = remember(game, vm.state.activePcId, vm.state.pcs, vm.state.quality, vm.state.res, vm.catalogVersion) {
        vm.estimate(game)
    }
    val verdict = verdictFor(est.avg, vm.state.thresholds)
    RigCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(game.title, style = MaterialTheme.typography.titleMedium, color = C.Text, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${game.year} · ${game.genre}", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                    if (game.id in vm.state.favorites) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.Favorite, contentDescription = "Favorite", tint = C.Red, modifier = Modifier.padding(0.dp))
                    }
                    if (game.id in vm.state.saved) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.Star, contentDescription = "Saved", tint = C.Amber)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("~${est.avgInt} FPS", style = MaterialTheme.typography.titleMedium, color = verdictColor(verdict))
                Spacer(Modifier.height(4.dp))
                VerdictChip(verdict)
            }
        }
    }
}

@Composable
fun HomeScreen(vm: AppVm, openGame: (String) -> Unit, goPc: () -> Unit, goGames: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val pc = vm.activePc
    val t = vm.state.thresholds

    val results = remember(query, vm.catalogVersion) {
        if (query.isBlank()) emptyList()
        else Catalog.games.filter { it.title.contains(query.trim(), ignoreCase = true) }.take(6)
    }
    val counts = remember(vm.state.activePcId, vm.state.pcs, vm.state.quality, vm.state.res, t, vm.catalogVersion) {
        val m = Verdict.values().associateWith { 0 }.toMutableMap()
        Catalog.games.forEach {
            val v = verdictFor(vm.estimate(it).avg, t)
            m[v] = (m[v] ?: 0) + 1
        }
        m
    }
    val recent = remember(vm.state.history, vm.catalogVersion) {
        vm.state.history.distinctBy { it.gameId }.mapNotNull { h -> Catalog.game(h.gameId)?.let { g -> g to h } }.take(5)
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(Modifier.padding(top = 12.dp)) {
                Wordmark()
                Spacer(Modifier.height(4.dp))
                Text("Can your PC run it?", style = MaterialTheme.typography.headlineLarge, color = C.Text)
            }
        }
        item {
            SearchField(query, { query = it }, "Search ${Catalog.games.size} games")
        }
        if (results.isNotEmpty()) {
            items(results, key = { "s_" + it.id }) { g -> GameRow(vm, g) { openGame(g.id) } }
        } else if (query.isNotBlank()) {
            item { Text("No game matches \"$query\".", color = C.Muted) }
        }
        item {
            RigCard(onClick = goPc) {
                Column {
                    Text("MY PC", style = MaterialTheme.typography.labelSmall, color = C.Muted)
                    Spacer(Modifier.height(6.dp))
                    Text(pc.name, style = MaterialTheme.typography.titleLarge, color = C.Text)
                    Spacer(Modifier.height(4.dp))
                    Text(pc.cpuName, style = MaterialTheme.typography.bodyMedium, color = C.Text)
                    Text(pc.gpuName, style = MaterialTheme.typography.bodyMedium, color = C.Text)
                    Text(
                        "${pc.ramGb} GB ${if (pc.dualChannel) "dual" else "single"}-channel · ${if (pc.ssd) "SSD" else "HDD"} · ${pc.resolution.label}",
                        style = MaterialTheme.typography.bodySmall, color = C.Muted
                    )
                }
            }
        }
        item {
            SectionTitle("Check settings")
            SettingsChips(vm)
        }
        item {
            SectionTitle("Quick results · ${vm.state.quality.label} · ${vm.state.res.label}")
            RigCard(onClick = goGames) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Verdict.values().forEach { v ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VerdictChip(v)
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${counts[v] ?: 0} games",
                                fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.Text
                            )
                        }
                    }
                    Text("Tap to browse. All numbers are estimates.", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                }
            }
        }
        item { SectionTitle("Recently checked") }
        if (recent.isEmpty()) {
            item { Text("Open any game to see it here.", color = C.Muted, style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(recent, key = { "r_" + it.first.id }) { (g, _) -> GameRow(vm, g) { openGame(g.id) } }
        }
    }
}

@Composable
fun GamesScreen(vm: AppVm, openGame: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var genre by rememberSaveable { mutableStateOf("All") }
    var onlyRunnable by rememberSaveable { mutableStateOf(false) }
    var onlyFav by rememberSaveable { mutableStateOf(false) }
    var onlySaved by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf("A-Z") }
    val t = vm.state.thresholds

    val list = remember(
        query, genre, onlyRunnable, onlyFav, onlySaved, sort,
        vm.state.activePcId, vm.state.pcs, vm.state.quality, vm.state.res, t, vm.state.favorites, vm.state.saved, vm.catalogVersion
    ) {
        Catalog.games.filter { g ->
            (query.isBlank() || g.title.contains(query.trim(), ignoreCase = true)) &&
                (genre == "All" || g.genre == genre) &&
                (!onlyFav || g.id in vm.state.favorites) &&
                (!onlySaved || g.id in vm.state.saved) &&
                (!onlyRunnable || vm.estimate(g).avg >= t.playable)
        }.let { l ->
            when (sort) {
                "Newest" -> l.sortedByDescending { it.year }
                "Best FPS" -> l.sortedByDescending { vm.estimate(it).avg }
                else -> l.sortedBy { it.title.lowercase() }
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("Games", "${list.size} of ${Catalog.games.size} shown") }
        item { SearchField(query, { query = it }, "Search games") }
        item {
            ChipRow(listOf("All") + Catalog.genres, genre, { it }, { genre = it })
        }
        item {
            ChipRow(
                listOf("My PC can run it", "Favorites", "Saved"),
                null,
                { it },
                {
                    when (it) {
                        "My PC can run it" -> onlyRunnable = !onlyRunnable
                        "Favorites" -> onlyFav = !onlyFav
                        else -> onlySaved = !onlySaved
                    }
                }
            )
            Text(
                listOfNotNull(
                    if (onlyRunnable) "Runnable only" else null,
                    if (onlyFav) "Favorites only" else null,
                    if (onlySaved) "Saved only" else null
                ).joinToString(" · ").ifEmpty { "Filters off" },
                style = MaterialTheme.typography.bodySmall, color = C.Muted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item { ChipRow(listOf("A-Z", "Newest", "Best FPS"), sort, { "Sort: $it" }, { sort = it }) }
        item { SettingsChips(vm) }
        if (list.isEmpty()) {
            item { Text("No games match these filters.", color = C.Muted) }
        }
        items(list, key = { it.id }) { g -> GameRow(vm, g) { openGame(g.id) } }
    }
}
