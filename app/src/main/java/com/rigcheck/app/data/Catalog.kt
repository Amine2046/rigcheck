package com.rigcheck.app.data

import android.content.Context
import java.io.File

/** In-memory catalog loaded from the bundled text databases plus an optional user-imported file. */
object Catalog {
    var gpus: List<Gpu> = emptyList()
        private set
    var cpus: List<Cpu> = emptyList()
        private set
    var games: List<Game> = emptyList()
        private set
    var rejectedLines: Int = 0
        private set

    private var gpuById: Map<String, Gpu> = emptyMap()
    private var cpuById: Map<String, Cpu> = emptyMap()
    private var gameById: Map<String, Game> = emptyMap()

    fun gpu(id: String?): Gpu? = if (id == null) null else gpuById[id]
    fun cpu(id: String?): Cpu? = if (id == null) null else cpuById[id]
    fun game(id: String?): Game? = if (id == null) null else gameById[id]

    val genres: List<String>
        get() = games.map { it.genre }.distinct().sorted()

    fun load(ctx: Context) {
        val lines = mutableListOf<String>()
        for (name in listOf("db_hardware.txt", "db_games.txt")) {
            ctx.assets.open(name).bufferedReader().useLines { seq -> lines.addAll(seq) }
        }
        val custom = File(ctx.filesDir, "custom_db.txt")
        if (custom.exists()) lines.addAll(custom.readLines())
        parse(lines)
    }

    private fun parse(lines: List<String>) {
        val g = LinkedHashMap<String, Gpu>()
        val c = LinkedHashMap<String, Cpu>()
        val gm = LinkedHashMap<String, Game>()
        var rejected = 0
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val p = line.split("|").map { it.trim() }
            try {
                when (p[0]) {
                    "gpu" -> g[p[1]] = Gpu(p[1], p[2], p[3].toDouble(), p[4] == "I", p[5].toDouble())
                    "cpu" -> c[p[1]] = Cpu(p[1], p[2], p[3].toDouble())
                    "game" -> gm[p[1]] = Game(
                        p[1], p[2], p[3].toInt(), p[4], p[5], p[6], p[7], p[8],
                        p[9].toInt(), p[10].toInt(), p[11].toInt(), p[12] == "1"
                    )
                    else -> rejected++
                }
            } catch (e: Exception) {
                rejected++
            }
        }
        // drop games that reference unknown hardware, so the engine never works with missing anchors
        val validGames = gm.values.filter {
            g.containsKey(it.minGpu) && g.containsKey(it.recGpu) && c.containsKey(it.minCpu) && c.containsKey(it.recCpu)
        }
        rejected += gm.size - validGames.size
        gpus = g.values.sortedBy { it.name }
        cpus = c.values.sortedBy { it.name }
        games = validGames.sortedBy { it.title.lowercase() }
        gpuById = g
        cpuById = c
        gameById = validGames.associateBy { it.id }
        rejectedLines = rejected
    }

    /** Appends valid lines from a user-supplied file (same format as the bundled databases) and reloads. */
    fun importText(ctx: Context, text: String): Int {
        val valid = text.lines().map { it.trim() }.filter {
            it.startsWith("gpu|") || it.startsWith("cpu|") || it.startsWith("game|")
        }
        if (valid.isEmpty()) return 0
        val custom = File(ctx.filesDir, "custom_db.txt")
        custom.appendText(valid.joinToString("\n", postfix = "\n"))
        load(ctx)
        return valid.size
    }

    fun clearCustom(ctx: Context) {
        File(ctx.filesDir, "custom_db.txt").delete()
        load(ctx)
    }
}
