package app.skindiary.domain

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinAnalysisTest {
    private val skin = 0xFFE0B09A.toInt()
    private val spot = 0xFFD04040.toInt()
    private val white = 0xFFFFFFFF.toInt()

    private fun patch(color: Int = skin, edit: (IntArray) -> Unit = {}): Patch {
        val pixels = IntArray(PATCH_SIZE * PATCH_SIZE) { color }
        edit(pixels)
        return Patch(PATCH_SIZE, PATCH_SIZE, pixels)
    }

    private fun faces(
        forehead: Patch = patch(),
        nose: Patch = patch(),
        left: Patch = patch(),
        right: Patch = patch(),
    ) = FacePatches(forehead, nose, left, right)

    private fun block(pixels: IntArray, x: Int, y: Int, size: Int, color: Int) {
        for (dy in 0 until size) for (dx in 0 until size) {
            pixels[(y + dy) * PATCH_SIZE + x + dx] = color
        }
    }

    @Test
    fun evenSkinHasNoBlemishOilOrRoughness() {
        val metrics = analyzeSkin(faces()).metrics!!
        assertEquals(0.0, metrics.blemishes, 0.0)
        assertEquals(0.0, metrics.oiliness, 0.0)
        assertEquals(0.0, metrics.roughness, 1e-9)
    }

    @Test
    fun countsRedSpotsOnCheeks() {
        val withSpot = patch { block(it, 40, 40, 4, spot) }
        assertEquals(1.0, analyzeSkin(faces(left = withSpot)).metrics!!.blemishes, 0.0)
        assertEquals(2.0, analyzeSkin(faces(left = withSpot, right = withSpot)).metrics!!.blemishes, 0.0)
    }

    @Test
    fun ignoresSpecksAndWideRedAreas() {
        val speck = patch { block(it, 40, 40, 1, spot) }
        val wide = patch { block(it, 10, 10, 50, spot) }
        assertEquals(0.0, analyzeSkin(faces(left = speck, right = wide)).metrics!!.blemishes, 0.0)
    }

    @Test
    fun shinyForeheadRaisesOiliness() {
        val shiny = patch { block(it, 0, 0, 48, white) }
        val metrics = analyzeSkin(faces(forehead = shiny)).metrics!!
        assertEquals(0.125, metrics.oiliness, 1e-9)
    }

    @Test
    fun rednessRisesWithRedderCheeks() {
        val normal = analyzeSkin(faces()).metrics!!.redness
        val redder = analyzeSkin(faces(left = patch(0xFFE09090.toInt()), right = patch(0xFFE09090.toInt()))).metrics!!.redness
        assertTrue(redder > normal)
    }

    @Test
    fun rejectsBadLighting() {
        val dark = patch(0xFF101010.toInt())
        assertEquals(AnalysisIssue.TOO_DARK, analyzeSkin(faces(dark, dark, dark, dark)).issue)
        assertEquals(AnalysisIssue.TOO_BRIGHT, analyzeSkin(faces(white.let { patch(it) }, patch(white), patch(white), patch(white))).issue)
        val result = analyzeSkin(faces(left = patch(0xFFC0C0C0.toInt()), right = patch(0xFF808080.toInt())))
        assertEquals(AnalysisIssue.UNEVEN_LIGHT, result.issue)
        assertNull(result.metrics)
    }

    private fun metrics(redness: Double = 10.0, blemishes: Double = 5.0) =
        SkinMetrics(redness, 0.1, 30.0, blemishes, 2.0)

    private fun record(id: Long, day: Int, metrics: SkinMetrics?) = SkinRecord(
        id = id,
        takenAt = LocalDateTime.of(2026, 12, day, 20, 0),
        photoFile = "$id.jpg",
        feeling = SkinFeeling.GOOD,
        metrics = metrics,
    )

    @Test
    fun radarShowsImprovementOutward() {
        val base = metrics()
        assertEquals(0.5, radarValue(Metric.REDNESS, base, base), 0.0)
        assertEquals(1.0, radarValue(Metric.REDNESS, metrics(redness = 0.0), base), 0.0)
        assertEquals(0.0, radarValue(Metric.BLEMISHES, metrics(blemishes = 50.0), base), 0.0)
    }

    @Test
    fun radarUsesChosenOrEarliestBaseline() {
        val records = listOf(
            record(3, 12, metrics(blemishes = 1.0)),
            record(2, 8, metrics(blemishes = 3.0)),
            record(1, 1, null),
            record(4, 5, metrics(blemishes = 9.0)),
        )
        assertEquals(4L, pickBaseline(records, null)?.id)
        assertEquals(2L, pickBaseline(records, 2L)?.id)
        assertEquals(4L, pickBaseline(records, 99L)?.id)
        val radar = buildRadar(records, null)!!
        assertEquals(12, radar.latestDate.dayOfMonth)
        assertTrue(radar.values.getValue(Metric.BLEMISHES) > 0.5)
    }

    @Test
    fun radarNeedsTwoAnalyzedRecords() {
        assertNull(buildRadar(listOf(record(1, 1, metrics())), null))
        assertNull(buildRadar(listOf(record(1, 1, null), record(2, 2, null)), null))
    }
}
