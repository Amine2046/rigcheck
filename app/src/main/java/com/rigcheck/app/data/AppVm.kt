package com.rigcheck.app.data

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlinx.serialization.json.Json
import java.io.File

class AppVm(app: Application) : AndroidViewModel(app) {
    private val file = File(app.filesDir, "state.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    var state by mutableStateOf(loadState())
        private set

    /** bumps whenever the catalog changes (database import) so screens recompute */
    var catalogVersion by mutableStateOf(0)
        private set

    private fun loadState(): AppState {
        return try {
            if (file.exists()) json.decodeFromString(AppState.serializer(), file.readText()) else AppState()
        } catch (e: Exception) {
            AppState()
        }
    }

    private fun update(f: (AppState) -> AppState) {
        state = f(state)
        try {
            file.writeText(json.encodeToString(AppState.serializer(), state))
        } catch (e: Exception) {
            // storage problems must never crash the app
        }
    }

    val activePc: PcConfig
        get() = state.pcs.firstOrNull { it.id == state.activePcId } ?: state.pcs.first()

    fun setActive(id: String) = update { it.copy(activePcId = id) }

    fun savePc(pc: PcConfig, makeActive: Boolean = false) = update { s ->
        val exists = s.pcs.any { it.id == pc.id }
        val list = if (exists) s.pcs.map { if (it.id == pc.id) pc else it } else s.pcs + pc
        s.copy(pcs = list, activePcId = if (makeActive || !exists) pc.id else s.activePcId)
    }

    fun deletePc(id: String) = update { s ->
        if (s.pcs.size <= 1) s else {
            val list = s.pcs.filter { it.id != id }
            s.copy(pcs = list, activePcId = if (s.activePcId == id) list.first().id else s.activePcId)
        }
    }

    fun toggleFavorite(gameId: String) = update { s ->
        s.copy(favorites = if (gameId in s.favorites) s.favorites - gameId else s.favorites + gameId)
    }

    fun toggleSaved(gameId: String) = update { s ->
        s.copy(saved = if (gameId in s.saved) s.saved - gameId else s.saved + gameId)
    }

    fun setQuality(q: Quality) = update { it.copy(quality = q) }
    fun setRes(r: Res) = update { it.copy(res = r) }
    fun setThresholds(t: Thresholds) = update { it.copy(thresholds = t) }
    fun clearHistory() = update { it.copy(history = emptyList()) }

    fun record(gameId: String, est: Estimate) = update { s ->
        val pc = s.pcs.firstOrNull { it.id == s.activePcId } ?: return@update s
        val entry = HistoryEntry(
            gameId, pc.id, s.quality, s.res, est.avgInt,
            verdictFor(est.avg, s.thresholds).label, System.currentTimeMillis()
        )
        val rest = s.history.filterNot {
            it.gameId == gameId && it.pcId == pc.id && it.quality == s.quality && it.res == s.res
        }
        s.copy(history = (listOf(entry) + rest).take(100))
    }

    fun estimate(game: Game, pc: PcConfig = activePc, q: Quality = state.quality, r: Res = state.res): Estimate =
        FpsEngine.estimate(pc, game, q, r)

    fun importDatabase(text: String): Int {
        val n = Catalog.importText(getApplication(), text)
        catalogVersion++
        return n
    }

    fun resetDatabase() {
        Catalog.clearCustom(getApplication())
        catalogVersion++
    }
}
