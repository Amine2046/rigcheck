package com.rigcheck.app.data

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class Verdict(val label: String) {
    EXCELLENT("Excellent"),
    PLAYABLE("Playable"),
    STRUGGLING("Struggling"),
    NOT_RECOMMENDED("Not recommended")
}

enum class Limiter(val label: String) {
    GPU("Graphics card"),
    CPU("Processor"),
    RAM("Memory"),
    BALANCED("Balanced")
}

enum class Confidence(val label: String) {
    MEDIUM("Calculated estimate"),
    LOW("Rough estimate")
}

data class Estimate(
    val avg: Double,
    val low: Double,
    val high: Double,
    val gpuFps: Double,
    val cpuFps: Double,
    val limiter: Limiter,
    val confidence: Confidence,
    val notes: List<String>
) {
    val avgInt: Int get() = avg.roundToInt()
}

fun verdictFor(fps: Double, t: Thresholds): Verdict = when {
    fps >= t.excellent -> Verdict.EXCELLENT
    fps >= t.playable -> Verdict.PLAYABLE
    fps >= t.struggling -> Verdict.STRUGGLING
    else -> Verdict.NOT_RECOMMENDED
}

/**
 * FPS estimation. No measured benchmarks are bundled, so every result is a CALCULATED estimate.
 *
 * Calibration idea: a publisher's minimum spec is assumed to give ~30 FPS at 1080p Low, and the
 * recommended spec ~60 FPS at 1080p High. A power law through those two anchor points (per game)
 * turns any other GPU/CPU score into an FPS figure. Resolution, quality, memory channel and RAM
 * capacity then adjust the result. Replace [anchorsFor] with real benchmark lookups to improve it.
 */
object FpsEngine {
    private const val REF_PIXELS = 1920.0 * 1080.0
    private const val MIN_SPEC_FPS = 30.0
    private const val REC_SPEC_FPS = 60.0

    /**
     * Power-law curve anchored on the recommended spec (recScore -> fRec). The slope comes from the
     * min/rec spread of that game but is capped, because real scaling is rarely steeper than ~1.2.
     */
    private fun curve(score: Double, minS: Double, recS: Double, fMin: Double, fRec: Double): Double {
        val s = max(score, 0.5)
        val hi = max(recS, minS * 1.05)
        val k = (ln(fRec / fMin) / ln(hi / minS)).coerceIn(0.6, 1.2)
        return fRec * (s / hi).pow(k)
    }

    private fun gpuScoreOf(pc: PcConfig): Double = Catalog.gpu(pc.gpuId)?.score ?: pc.gpuScore
    private fun cpuScoreOf(pc: PcConfig): Double = Catalog.cpu(pc.cpuId)?.score ?: pc.cpuScore
    private fun integratedOf(pc: PcConfig): Boolean = Catalog.gpu(pc.gpuId)?.integrated ?: pc.gpuIntegrated

    private fun qualityCpuFactor(q: Quality): Double = when (q) {
        Quality.LOW -> 1.05
        Quality.MEDIUM -> 1.02
        Quality.HIGH -> 1.0
        Quality.ULTRA -> 0.95
    }

    fun estimate(pc: PcConfig, g: Game, q: Quality, r: Res): Estimate {
        val notes = mutableListOf<String>()
        val integrated = integratedOf(pc)

        val minG = Catalog.gpu(g.minGpu)?.score ?: 20.0
        val recG = Catalog.gpu(g.recGpu)?.score ?: 100.0
        val minC = Catalog.cpu(g.minCpu)?.score ?: 50.0
        val recC = Catalog.cpu(g.recCpu)?.score ?: 100.0

        // ---- GPU side ----
        var gpuScore = gpuScoreOf(pc)
        if (integrated) {
            if (!pc.dualChannel) {
                gpuScore *= 0.72
                notes.add("Integrated graphics use system RAM as video memory. Single-channel memory roughly halves the bandwidth, so graphics speed was cut by about 28%.")
            }
            if (pc.ramGb <= 8) {
                gpuScore *= 0.92
                notes.add("With 8 GB or less, part of your RAM is shared with the integrated GPU, leaving little for the game.")
            }
        }
        val gpuHigh1080 = curve(gpuScore, minG, recG, MIN_SPEC_FPS / Quality.LOW.mult, REC_SPEC_FPS)
        val resExp = if (integrated) 0.95 else 0.85
        val resFactor = (REF_PIXELS / r.pixels).pow(resExp)
        var gpuFps = gpuHigh1080 * q.mult * resFactor

        // ---- CPU side ----
        var cpuFps = curve(cpuScoreOf(pc), minC, recC, MIN_SPEC_FPS, REC_SPEC_FPS) * qualityCpuFactor(q)
        if (!pc.dualChannel) {
            cpuFps *= 0.94
            if (!integrated) notes.add("Single-channel memory costs a few percent of CPU-bound performance.")
        }

        // ---- RAM capacity ----
        val effectiveRam = pc.ramGb - if (integrated) 1.5 else 0.0
        var ramLimited = false
        var ramFactor = 1.0
        if (pc.ramGb < g.minRam) {
            ramFactor = 0.55
            ramLimited = true
            notes.add("Your usable RAM is below the ${g.minRam} GB minimum, so expect heavy stuttering and slow loading.")
        } else if (effectiveRam < g.recRam) {
            ramFactor = 0.92
            notes.add("RAM is below the ${g.recRam} GB recommended for this game, which can cause stutter.")
        }
        gpuFps *= ramFactor
        cpuFps *= ramFactor

        // ---- combine: smooth minimum of the two limits ----
        val g1 = max(gpuFps, 0.5)
        val c1 = max(cpuFps, 0.5)
        var avg = (g1.pow(-3.0) + c1.pow(-3.0)).pow(-1.0 / 3.0)
        avg = avg.coerceIn(1.0, 360.0)

        val limiter = when {
            ramLimited -> Limiter.RAM
            g1 < c1 * 0.9 -> Limiter.GPU
            c1 < g1 * 0.9 -> Limiter.CPU
            else -> Limiter.BALANCED
        }

        // ---- storage ----
        var lowSkew = 1.0
        if (g.ssdRec && !pc.ssd) {
            lowSkew = 0.9
            notes.add("This game recommends an SSD. On a hard drive expect long loading and texture pop-in. Average FPS is mostly unaffected but 1% lows are worse.")
        }

        // ---- confidence and range ----
        var confidence = Confidence.MEDIUM
        var width = 0.18
        if (pc.manual) {
            confidence = Confidence.LOW
            width = 0.32
            notes.add("A manually entered component was used. Its performance class is a guess, so the range is wider.")
        }
        if (integrated) {
            confidence = Confidence.LOW
            width = max(width, 0.30)
            notes.add("Integrated graphics vary a lot with memory speed and driver version, so this estimate is less certain.")
        }
        val ratio = gpuScore / recG
        if (ratio > 4.0 || ratio < 0.4 * (minG / recG)) {
            confidence = Confidence.LOW
            width = max(width, 0.30)
            notes.add("Your GPU is far outside the range this game's published requirements describe, so treat the number as rough.")
        }
        val low = max(avg * (1 - width) * lowSkew, 0.5)
        val high = avg * (1 + width)

        return Estimate(avg, low, high, gpuFps, cpuFps, limiter, confidence, notes)
    }

    fun explain(e: Estimate, pc: PcConfig): String {
        val integrated = integratedOf(pc)
        return when (e.limiter) {
            Limiter.GPU ->
                if (integrated) "Your integrated graphics are the main limit. They share system RAM and have far less raw power than a dedicated card."
                else "Your graphics card is the main limit. Lower the quality or the resolution to gain FPS."
            Limiter.CPU ->
                "Your processor is the main limit. Lowering graphics will help less than usual because the CPU, not the GPU, sets the ceiling."
            Limiter.RAM ->
                "Memory is the main limit. The game wants more RAM than your PC can give it, so it pages to disk."
            Limiter.BALANCED ->
                "CPU and GPU are fairly balanced for this game. Upgrading only one of them will give a modest gain."
        }
    }

    /** Suggests single-component upgrades that reach [target] FPS, tested with the same engine. */
    fun upgrades(pc: PcConfig, g: Game, q: Quality, r: Res, target: Double): List<String> {
        val base = estimate(pc, g, q, r)
        if (base.avg >= target) return emptyList()
        val out = mutableListOf<String>()
        val curGpu = gpuScoreOf(pc)
        val curCpu = cpuScoreOf(pc)

        if (!pc.dualChannel) {
            val e = estimate(pc.copy(dualChannel = true), g, q, r)
            if (e.avg > base.avg * 1.05) {
                out.add("Add a second matching RAM stick for dual-channel memory: about ${e.avgInt} FPS (was ${base.avgInt}).")
            }
        }
        if (pc.ramGb < g.recRam) {
            out.add("Upgrade to ${max(g.recRam, 16)} GB of RAM (dual-channel) to meet this game's recommended memory.")
        }
        if (!pc.ssd && g.ssdRec) out.add("Install the game on an SSD for far shorter loads.")

        if (base.limiter == Limiter.GPU || base.limiter == Limiter.BALANCED || base.limiter == Limiter.RAM) {
            val pick = Catalog.gpus.filter { !it.integrated && it.score > curGpu * 1.2 }.sortedBy { it.score }
                .firstOrNull { estimate(pc.copy(gpuId = it.id, gpuName = it.name, gpuScore = it.score, gpuIntegrated = false, manual = false), g, q, r).avg >= target }
            if (pick != null) {
                val e = estimate(pc.copy(gpuId = pick.id, gpuName = pick.name, gpuScore = pick.score, gpuIntegrated = false, manual = false), g, q, r)
                out.add("Graphics card: something like the ${pick.name} would reach roughly ${e.avgInt} FPS (estimate).")
            }
        }
        if (base.limiter == Limiter.CPU || base.limiter == Limiter.BALANCED) {
            val pick = Catalog.cpus.filter { it.score > curCpu * 1.2 }.sortedBy { it.score }
                .firstOrNull { estimate(pc.copy(cpuId = it.id, cpuName = it.name, cpuScore = it.score, manual = false), g, q, r).avg >= target }
            if (pick != null) {
                val e = estimate(pc.copy(cpuId = pick.id, cpuName = pick.name, cpuScore = pick.score, manual = false), g, q, r)
                out.add("Processor: something like the ${pick.name} would reach roughly ${e.avgInt} FPS (estimate).")
            }
        }
        if (out.none { it.startsWith("Graphics card") || it.startsWith("Processor") }) {
            out.add("No single CPU or GPU swap reaches ${target.roundToInt()} FPS here. Lower the quality or resolution, or plan a combined upgrade.")
        }
        out.add("Parts and prices were not checked. These are performance classes, not shopping advice.")
        return out
    }
}
