package xyz.siwane.shizucorefetch.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class RefreshMorphGeometryTest {
    private fun contour(phase: Float): List<Pair<Float, Float>> {
        val x = FloatArray(RefreshMorphGeometry.points)
        val y = FloatArray(RefreshMorphGeometry.points)
        RefreshMorphGeometry.writeContour(phase, x, y)
        return x.zip(y)
    }

    @Test fun pentagonFlowerAndDiscAreDifferentSilhouettes() {
        fun span(at: Float): Float {
            val radii = contour(at).map { (x, y) -> hypot(x, y) }
            return radii.max() - radii.min()
        }
        assertTrue(span(0f) > .12f)
        assertTrue(span(1f / 3) > .18f)
        assertTrue(span(2f / 3) < .01f)
    }

    @Test fun cycleWrapsWithoutAVisibleJumpAndStaysWithinItsContainer() {
        assertEquals(contour(0f), contour(1f))
        assertEquals(contour(0f), contour(Float.NaN))
        val before = contour(.9999f)
        val after = contour(.0001f)
        assertTrue(before.zip(after).all { (p, q) -> abs(p.first - q.first) < .002f && abs(p.second - q.second) < .002f })
        for (step in 0..60) {
            assertTrue(contour(step / 60f).all { (x, y) -> hypot(x, y) in .74f..1f })
        }
    }
}
