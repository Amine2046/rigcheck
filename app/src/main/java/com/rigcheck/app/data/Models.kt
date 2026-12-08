package com.rigcheck.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class Quality(val label: String, val mult: Double) {
    LOW("Low", 1.45),
    MEDIUM("Medium", 1.2),
    HIGH("High", 1.0),
    ULTRA("Ultra", 0.78)
}

@Serializable
enum class Res(val label: String, val w: Int, val h: Int) {
    R720("720p", 1280, 720),
    R900("900p", 1600, 900),
    R1080("1080p", 1920, 1080),
    R1440("1440p", 2560, 1440),
    R4K("4K", 3840, 2160);

    val pixels: Double get() = w.toDouble() * h.toDouble()
}

data class Gpu(
    val id: String,
    val name: String,
    val score: Double,
    val integrated: Boolean,
    val vramGb: Double
)

data class Cpu(val id: String, val name: String, val score: Double)

data class Game(
    val id: String,
    val title: String,
    val year: Int,
    val genre: String,
    val minGpu: String,
    val minCpu: String,
    val recGpu: String,
    val recCpu: String,
    val minRam: Int,
    val recRam: Int,
    val storageGb: Int,
    val ssdRec: Boolean
)

@Serializable
data class Thresholds(
    val excellent: Int = 60,
    val playable: Int = 30,
    val struggling: Int = 20
)

@Serializable
data class PcConfig(
    val id: String,
    val name: String,
    val cpuId: String? = null,
    val cpuName: String,
    val cpuScore: Double,
    val gpuId: String? = null,
    val gpuName: String,
    val gpuScore: Double,
    val gpuIntegrated: Boolean,
    val ramGb: Int,
    val dualChannel: Boolean,
    val ssd: Boolean,
    val resolution: Res = Res.R1080,
    val manual: Boolean = false
)

@Serializable
data class HistoryEntry(
    val gameId: String,
    val pcId: String,
    val quality: Quality,
    val res: Res,
    val fps: Int,
    val verdict: String,
    val time: Long
)

fun examplePc() = PcConfig(
    id = "example",
    name = "Example PC",
    cpuId = "i5_10500",
    cpuName = "Intel Core i5-10500",
    cpuScore = 100.0,
    gpuId = "intel_uhd630",
    gpuName = "Intel UHD Graphics 630",
    gpuScore = 12.0,
    gpuIntegrated = true,
    ramGb = 8,
    dualChannel = false,
    ssd = false,
    resolution = Res.R1080
)

@Serializable
data class AppState(
    val pcs: List<PcConfig> = listOf(examplePc()),
    val activePcId: String = "example",
    val favorites: List<String> = emptyList(),
    val saved: List<String> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val thresholds: Thresholds = Thresholds(),
    val quality: Quality = Quality.MEDIUM,
    val res: Res = Res.R1080
)
