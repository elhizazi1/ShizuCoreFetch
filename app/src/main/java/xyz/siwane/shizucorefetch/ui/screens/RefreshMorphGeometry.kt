package xyz.siwane.shizucorefetch.ui.screens

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Small, closed contours with identical topology so a refresh never turns into a stroked spinner. */
internal object RefreshMorphGeometry {
    const val points = 60
    private const val outlines = 3
    private val angles = DoubleArray(points) { 2 * PI * it / points }
    private val pentagon = run {
        val step = 2 * PI / 5
        val raw = DoubleArray(points) { i -> .99 * cos(step / 2) / cos(angles[i] % step - step / 2) }
        FloatArray(points) { i ->
            (raw[(i + points - 1) % points] * .18 + raw[i] * .64 + raw[(i + 1) % points] * .18).toFloat()
        }
    }
    private val flower = FloatArray(points) { i -> (.88 + .105 * cos(angles[i] * 8)).toFloat() }
    private val disc = FloatArray(points) { .90f }
    private val contours = arrayOf(pentagon, flower, disc)
    private val unitX = FloatArray(points) { sin(angles[it]).toFloat() }
    private val unitY = FloatArray(points) { -cos(angles[it]).toFloat() }

    /** Both arrays are owned and reused by the draw cache, with no allocation each frame. */
    fun writeContour(phase: Float, x: FloatArray, y: FloatArray) {
        require(x.size == points && y.size == points)
        val unit = if (phase.isFinite()) ((phase % 1f) + 1f) % 1f else 0f
        val tick = unit * outlines
        val from = tick.toInt().coerceAtMost(outlines - 1)
        val f = tick - from
        val ease = f * f * (3f - 2f * f)
        val first = contours[from]
        val next = contours[(from + 1) % outlines]
        // One tenth-turn swing each way, zero at the loop seam.
        val angle = .34 * sin(2 * PI * unit)
        val c = cos(angle).toFloat()
        val s = sin(angle).toFloat()
        for (i in 0 until points) {
            val radius = first[i] + (next[i] - first[i]) * ease
            x[i] = (unitX[i] * c - unitY[i] * s) * radius
            y[i] = (unitX[i] * s + unitY[i] * c) * radius
        }
    }
}
