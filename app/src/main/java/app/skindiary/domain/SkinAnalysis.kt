package app.skindiary.domain

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.pow

/** 每個分析區塊縮成的邊長（像素） */
const val PATCH_SIZE = 96

// 以下門檻都是第一版的估計值，要用實際照片校正
const val MIN_FACE_LIGHTNESS = 25.0
const val MAX_FACE_LIGHTNESS = 92.0
const val MAX_CHEEK_LIGHTNESS_DIFF = 15.0
const val OIL_LIGHTNESS_MARGIN = 12.0
const val BLEMISH_REDNESS_MARGIN = 6.0
const val MIN_BLOB_AREA = 4
const val MAX_BLOB_FRACTION = 0.1

enum class Metric {
    REDNESS,
    OILINESS,
    DULLNESS,
    BLEMISHES,
    ROUGHNESS,
}

/** 數字越大越不好 */
data class SkinMetrics(
    val redness: Double,
    val oiliness: Double,
    val dullness: Double,
    val blemishes: Double,
    val roughness: Double,
) {
    operator fun get(metric: Metric): Double = when (metric) {
        Metric.REDNESS -> redness
        Metric.OILINESS -> oiliness
        Metric.DULLNESS -> dullness
        Metric.BLEMISHES -> blemishes
        Metric.ROUGHNESS -> roughness
    }
}

enum class AnalysisIssue {
    NO_FACE,
    TOO_DARK,
    TOO_BRIGHT,
    UNEVEN_LIGHT,
    FAILED,
}

data class AnalysisOutcome(val metrics: SkinMetrics?, val issue: AnalysisIssue?)

/** ARGB 像素，大小固定為 [PATCH_SIZE] 見方 */
class Patch(val width: Int, val height: Int, val pixels: IntArray) {
    init {
        require(pixels.size == width * height)
    }
}

class FacePatches(
    val forehead: Patch,
    val nose: Patch,
    val leftCheek: Patch,
    val rightCheek: Patch,
)

private class LabPatch(val width: Int, val l: DoubleArray, val a: DoubleArray)

private fun linear(channel: Int): Double {
    val v = channel / 255.0
    return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
}

private fun labF(t: Double): Double = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116.0

private fun Patch.toLab(): LabPatch {
    val l = DoubleArray(pixels.size)
    val a = DoubleArray(pixels.size)
    for (i in pixels.indices) {
        val r = linear((pixels[i] shr 16) and 0xFF)
        val g = linear((pixels[i] shr 8) and 0xFF)
        val b = linear(pixels[i] and 0xFF)
        val x = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b) / 0.95047
        val y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        val fx = labF(x)
        val fy = labF(y)
        l[i] = 116.0 * fy - 16.0
        a[i] = 500.0 * (fx - fy)
    }
    return LabPatch(width, l, a)
}

private fun countBlobs(patch: LabPatch, threshold: Double): Int {
    val n = patch.l.size
    val width = patch.width
    val maxArea = (n * MAX_BLOB_FRACTION).toInt()
    val seen = BooleanArray(n)
    val stack = IntArray(n)
    var count = 0
    for (start in 0 until n) {
        if (seen[start] || patch.a[start] <= threshold) continue
        var top = 0
        stack[top++] = start
        seen[start] = true
        var area = 0
        while (top > 0) {
            val cur = stack[--top]
            area++
            val x = cur % width
            val neighbors = intArrayOf(
                if (x > 0) cur - 1 else -1,
                if (x < width - 1) cur + 1 else -1,
                if (cur >= width) cur - width else -1,
                if (cur + width < n) cur + width else -1,
            )
            for (next in neighbors) {
                if (next >= 0 && !seen[next] && patch.a[next] > threshold) {
                    seen[next] = true
                    stack[top++] = next
                }
            }
        }
        if (area in MIN_BLOB_AREA..maxArea) count++
    }
    return count
}

/** 每個像素和周圍 8 格平均的差距，平均值 */
private fun roughnessOf(patch: LabPatch): Double {
    val w = patch.width
    val h = patch.l.size / w
    var sum = 0.0
    var count = 0
    for (y in 1 until h - 1) {
        for (x in 1 until w - 1) {
            var around = 0.0
            for (dy in -1..1) for (dx in -1..1) {
                if (dx != 0 || dy != 0) around += patch.l[(y + dy) * w + x + dx]
            }
            sum += abs(patch.l[y * w + x] - around / 8.0)
            count++
        }
    }
    return if (count == 0) 0.0 else sum / count
}

fun analyzeSkin(patches: FacePatches): AnalysisOutcome {
    val forehead = patches.forehead.toLab()
    val nose = patches.nose.toLab()
    val left = patches.leftCheek.toLab()
    val right = patches.rightCheek.toLab()
    val all = listOf(forehead, nose, left, right)

    val meanL = all.sumOf { it.l.sum() } / all.sumOf { it.l.size }
    if (meanL < MIN_FACE_LIGHTNESS) return AnalysisOutcome(null, AnalysisIssue.TOO_DARK)
    if (meanL > MAX_FACE_LIGHTNESS) return AnalysisOutcome(null, AnalysisIssue.TOO_BRIGHT)
    if (abs(left.l.average() - right.l.average()) > MAX_CHEEK_LIGHTNESS_DIFF) {
        return AnalysisOutcome(null, AnalysisIssue.UNEVEN_LIGHT)
    }

    val cheeks = listOf(left, right)
    val cheekL = cheeks.sumOf { it.l.sum() } / cheeks.sumOf { it.l.size }
    val cheekA = cheeks.sumOf { it.a.sum() } / cheeks.sumOf { it.a.size }

    val oilyArea = listOf(forehead, nose)
    val shiny = oilyArea.sumOf { patch -> patch.l.count { it > cheekL + OIL_LIGHTNESS_MARGIN } }
    val oiliness = shiny.toDouble() / oilyArea.sumOf { it.l.size }

    val blemishes = cheeks.sumOf { patch ->
        countBlobs(patch, patch.a.average() + BLEMISH_REDNESS_MARGIN)
    }

    return AnalysisOutcome(
        metrics = SkinMetrics(
            redness = cheekA,
            oiliness = oiliness,
            dullness = 100.0 - meanL,
            blemishes = blemishes.toDouble(),
            roughness = cheeks.map(::roughnessOf).average(),
        ),
        issue = null,
    )
}

/** 這個差距算「完全進步／退步」 */
private fun scaleOf(metric: Metric): Double = when (metric) {
    Metric.REDNESS -> 8.0
    Metric.OILINESS -> 0.15
    Metric.DULLNESS -> 10.0
    Metric.BLEMISHES -> 6.0
    Metric.ROUGHNESS -> 2.0
}

/** 0.5 = 和基準一樣，越大越好，範圍 0 到 1 */
fun radarValue(metric: Metric, current: SkinMetrics, baseline: SkinMetrics): Double {
    val improvement = ((baseline[metric] - current[metric]) / scaleOf(metric)).coerceIn(-1.0, 1.0)
    return 0.5 + 0.5 * improvement
}

data class RadarData(
    val values: Map<Metric, Double>,
    val baselineDate: LocalDate,
    val latestDate: LocalDate,
)

/** 指定的基準還在就用它，否則用最早一筆有分數的 */
fun pickBaseline(records: List<SkinRecord>, baselineId: Long?): SkinRecord? {
    val analyzed = records.filter { it.metrics != null }
    return analyzed.firstOrNull { it.id == baselineId } ?: analyzed.minByOrNull { it.takenAt }
}

fun buildRadar(records: List<SkinRecord>, baselineId: Long?): RadarData? {
    val baseline = pickBaseline(records, baselineId) ?: return null
    val latest = records.filter { it.metrics != null }.maxByOrNull { it.takenAt } ?: return null
    val base = baseline.metrics ?: return null
    val now = latest.metrics ?: return null
    if (latest.id == baseline.id) return null
    return RadarData(
        values = Metric.entries.associateWith { radarValue(it, now, base) },
        baselineDate = baseline.takenAt.toLocalDate(),
        latestDate = latest.takenAt.toLocalDate(),
    )
}
